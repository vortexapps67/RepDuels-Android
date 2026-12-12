import {
  ref,
  set,
  update,
  get,
  onValue,
  onDisconnect,
  runTransaction,
  type Unsubscribe,
} from "firebase/database";
import {
  doc,
  setDoc,
  getDoc,
  runTransaction as runFirestoreTransaction,
} from "firebase/firestore";
import { database, firestore } from "../firebase";
import type {
  ExerciseType,
  MatchMode,
  MatchResult,
  UserProfile,
  LeaderboardEntry,
} from "../types";

export type DuelStatus = "waiting" | "countdown" | "active" | "finished";

export interface DuelParticipant {
  uid: string;
  username: string;
  country: string;
  elo?: number;
  reps: number;
  formScore?: number;
  connected: boolean;
  ready: boolean;
  lastUpdate: number;
}

export interface DuelRoomState {
  id: string;
  exercise: ExerciseType;
  mode: MatchMode;
  status: DuelStatus;
  startTime?: number;
  duration: number;
  hostUid: string;
  createdAt: number;
  participants: Record<string, DuelParticipant>;
}

export const COUNTDOWN_SECONDS = 5;
export const DEFAULT_DURATION_SECONDS = 60;
const MAX_REPS_PER_SECOND = 4; // Human physical ceiling for anti-cheat
const MIN_REP_INTERVAL_MS = 220;

/**
 * Subscribes to Firebase `.info/serverTimeOffset` to keep client clock
 * synchronized with Firebase servers.
 */
export function subscribeServerTimeOffset(
  onOffset: (offsetMs: number) => void
): Unsubscribe {
  const offsetRef = ref(database, ".info/serverTimeOffset");
  return onValue(offsetRef, (snap) => {
    const offset = typeof snap.val() === "number" ? snap.val() : 0;
    onOffset(offset);
  });
}

/**
 * Returns the estimated current server timestamp in milliseconds.
 */
export function getServerNow(serverOffsetMs: number): number {
  return Date.now() + serverOffsetMs;
}

/**
 * Computes remaining countdown and match seconds from server-synchronized `startTime`.
 */
export function computeDuelTimers(
  room: Pick<DuelRoomState, "status" | "startTime" | "duration">,
  serverOffsetMs: number
): { countdownRemaining: number; matchRemaining: number } {
  if (!room.startTime) {
    return {
      countdownRemaining: COUNTDOWN_SECONDS,
      matchRemaining: room.duration || DEFAULT_DURATION_SECONDS,
    };
  }

  const now = getServerNow(serverOffsetMs);
  const elapsedMs = now - room.startTime;
  const countdownMs = COUNTDOWN_SECONDS * 1000;
  const durationMs = (room.duration || DEFAULT_DURATION_SECONDS) * 1000;

  if (elapsedMs < countdownMs) {
    return {
      countdownRemaining: Math.max(0, Math.ceil((countdownMs - elapsedMs) / 1000)),
      matchRemaining: room.duration || DEFAULT_DURATION_SECONDS,
    };
  }

  const activeElapsedMs = elapsedMs - countdownMs;
  const matchRemaining = Math.max(
    0,
    Math.ceil((durationMs - activeElapsedMs) / 1000)
  );

  return {
    countdownRemaining: 0,
    matchRemaining,
  };
}

/**
 * Subscribes to real-time updates for `/duels/{roomId}`.
 */
export function subscribeDuelRoom(
  roomId: string,
  onRoomUpdate: (room: DuelRoomState | null) => void
): Unsubscribe {
  const roomRef = ref(database, `duels/${roomId}`);
  return onValue(roomRef, (snap) => {
    if (!snap.exists()) {
      onRoomUpdate(null);
      return;
    }
    onRoomUpdate(snap.val() as DuelRoomState);
  });
}

/**
 * Registers participant presence (`connected: true`) and `onDisconnect` handler
 * so disconnects are detected immediately and reconnections restore presence.
 */
export async function connectToDuelRoom(
  roomId: string,
  uid: string
): Promise<() => Promise<void>> {
  const participantRef = ref(database, `duels/${roomId}/participants/${uid}`);
  const connectedRef = ref(
    database,
    `duels/${roomId}/participants/${uid}/connected`
  );
  const lastUpdateRef = ref(
    database,
    `duels/${roomId}/participants/${uid}/lastUpdate`
  );

  await onDisconnect(connectedRef).set(false);
  await update(participantRef, {
    connected: true,
    lastUpdate: Date.now(),
  });

  // Also keep lastUpdate fresh on disconnect
  await onDisconnect(lastUpdateRef).set(Date.now());

  return async () => {
    await onDisconnect(connectedRef).cancel();
    await onDisconnect(lastUpdateRef).cancel();
    await update(participantRef, {
      connected: false,
      lastUpdate: Date.now(),
    });
  };
}

/**
 * Marks a player as ready. If all participants are connected and ready,
 * atomically transitions the room to `countdown` with a server-synchronized `startTime`.
 */
export async function setPlayerReady(
  roomId: string,
  uid: string,
  ready: boolean,
  serverOffsetMs = 0
): Promise<void> {
  const participantRef = ref(database, `duels/${roomId}/participants/${uid}`);
  await update(participantRef, {
    ready,
    lastUpdate: getServerNow(serverOffsetMs),
  });

  if (!ready) return;

  const roomRef = ref(database, `duels/${roomId}`);
  await runTransaction(roomRef, (current: DuelRoomState | null) => {
    if (!current || current.status !== "waiting") return current;

    const participants = Object.values(current.participants || {});
    const allReady =
      participants.length >= 2 &&
      participants.every((p) => p.ready && p.connected);

    if (allReady) {
      return {
        ...current,
        status: "countdown" as DuelStatus,
        startTime: getServerNow(serverOffsetMs),
      };
    }
    return current;
  });
}

/**
 * Transitions the room from `countdown` to `active` once the 5s countdown elapses.
 */
export async function activateDuelIfReady(
  roomId: string,
  serverOffsetMs: number
): Promise<void> {
  const roomRef = ref(database, `duels/${roomId}`);
  await runTransaction(roomRef, (current: DuelRoomState | null) => {
    if (!current || current.status !== "countdown" || !current.startTime) {
      return current;
    }
    const now = getServerNow(serverOffsetMs);
    if (now - current.startTime >= COUNTDOWN_SECONDS * 1000) {
      return {
        ...current,
        status: "active" as DuelStatus,
      };
    }
    return current;
  });
}

/**
 * Updates live rep count with basic anti-cheat validation:
 * - Rejects negative or decreasing reps.
 * - Enforces minimum interval & max human rep-per-second rate limit.
 */
export async function syncRepCount(
  roomId: string,
  uid: string,
  newReps: number,
  formScore = 100,
  serverOffsetMs = 0
): Promise<{ accepted: boolean; reason?: string }> {
  if (newReps < 0 || !Number.isFinite(newReps)) {
    return { accepted: false, reason: "Invalid rep count" };
  }

  const participantRef = ref(database, `duels/${roomId}/participants/${uid}`);
  const now = getServerNow(serverOffsetMs);
  let rejectionReason: string | undefined;

  const tx = await runTransaction(
    participantRef,
    (current: DuelParticipant | null) => {
      if (!current) {
        rejectionReason = "Participant not found";
        return current;
      }

      const deltaReps = newReps - (current.reps || 0);
      if (deltaReps <= 0) {
        rejectionReason = "Non-increasing rep count";
        return current;
      }

      const elapsedMs = Math.max(1, now - (current.lastUpdate || 0));
      if (elapsedMs < MIN_REP_INTERVAL_MS && deltaReps > 1) {
        rejectionReason = "Rate limit exceeded";
        return current;
      }

      const repsPerSec = (deltaReps * 1000) / elapsedMs;
      if (repsPerSec > MAX_REPS_PER_SECOND && elapsedMs > 500) {
        rejectionReason = "Rep velocity exceeds human limit";
        return current;
      }

      return {
        ...current,
        reps: newReps,
        formScore,
        lastUpdate: now,
      };
    }
  );

  if (!tx.committed) {
    return { accepted: false, reason: rejectionReason ?? "Transaction aborted" };
  }
  return { accepted: true };
}

function calculateEloDelta(
  playerElo: number,
  opponentElo: number,
  score: 1 | 0.5 | 0
): number {
  const k = 32;
  const expected = 1 / (1 + Math.pow(10, (opponentElo - playerElo) / 400));
  return Math.round(k * (score - expected));
}

function getRankTitle(elo: number): string {
  if (elo >= 2000) return "Grandmaster";
  if (elo >= 1700) return "Diamond";
  if (elo >= 1450) return "Platinum";
  if (elo >= 1200) return "Gold";
  if (elo >= 1000) return "Silver";
  return "Bronze";
}

/**
 * Completes the duel atomically in RTDB (`status = "finished"`),
 * persists `MatchResult` to Firestore (`/matches/{roomId}`),
 * and updates both players' `UserProfile` stats & `/leaderboard` entries.
 */
export async function completeDuelAndPersist(
  roomId: string,
  serverOffsetMs = 0
): Promise<MatchResult | null> {
  const roomRef = ref(database, `duels/${roomId}`);
  const tx = await runTransaction(roomRef, (current: DuelRoomState | null) => {
    if (!current) return current;
    if (current.status === "finished") return current;
    return {
      ...current,
      status: "finished" as DuelStatus,
    };
  });

  const roomSnap = await get(roomRef);
  if (!roomSnap.exists()) return null;
  const room = roomSnap.val() as DuelRoomState;

  // Avoid duplicate Firestore writes if already persisted
  const matchDocRef = doc(firestore, "matches", roomId);
  const existingMatch = await getDoc(matchDocRef);
  if (existingMatch.exists()) {
    return existingMatch.data() as MatchResult;
  }

  // Only proceed with persistence if we transitioned or it's finished without a record
  if (!tx.committed && room.status !== "finished") {
    return null;
  }

  const participants = Object.values(room.participants || {});
  if (participants.length < 2) return null;

  const [p1, p2] = participants;
  let winnerUid: string | "draw" = "draw";
  if (p1.reps > p2.reps) winnerUid = p1.uid;
  else if (p2.reps > p1.reps) winnerUid = p2.uid;

  const p1Elo = p1.elo ?? 1000;
  const p2Elo = p2.elo ?? 1000;

  const p1Score: 1 | 0.5 | 0 =
    winnerUid === "draw" ? 0.5 : winnerUid === p1.uid ? 1 : 0;
  const p2Score: 1 | 0.5 | 0 =
    winnerUid === "draw" ? 0.5 : winnerUid === p2.uid ? 1 : 0;

  const p1Delta =
    room.mode === "ranked" ? calculateEloDelta(p1Elo, p2Elo, p1Score) : 0;
  const p2Delta =
    room.mode === "ranked" ? calculateEloDelta(p2Elo, p1Elo, p2Score) : 0;

  const completedAt = getServerNow(serverOffsetMs);

  const matchResult: MatchResult = {
    matchId: roomId,
    exercise: room.exercise,
    mode: room.mode,
    winnerUid,
    durationSeconds: room.duration || DEFAULT_DURATION_SECONDS,
    completedAt,
    players: [
      {
        uid: p1.uid,
        displayName: p1.username,
        reps: p1.reps,
        formScore: p1.formScore ?? 100,
        eloBefore: p1Elo,
        eloAfter: p1Elo + p1Delta,
        eloDelta: p1Delta,
      },
      {
        uid: p2.uid,
        displayName: p2.username,
        reps: p2.reps,
        formScore: p2.formScore ?? 100,
        eloBefore: p2Elo,
        eloAfter: p2Elo + p2Delta,
        eloDelta: p2Delta,
      },
    ],
  };

  await setDoc(matchDocRef, matchResult);

  // Update both users' profiles and leaderboard entries
  await Promise.all(
    matchResult.players.map(async (player) => {
      const userRef = doc(firestore, "users", player.uid);
      const leaderboardRef = doc(firestore, "leaderboard", player.uid);
      const won = winnerUid === player.uid;
      const lost = winnerUid !== "draw" && winnerUid !== player.uid;
      const drew = winnerUid === "draw";

      await runFirestoreTransaction(firestore, async (fsTx) => {
        const userSnap = await fsTx.get(userRef);
        const now = Date.now();
        const existing = userSnap.exists()
          ? (userSnap.data() as UserProfile)
          : null;

        const newElo = Math.max(100, (existing?.elo ?? player.eloBefore) + player.eloDelta);
        const newWins = (existing?.wins ?? 0) + (won ? 1 : 0);
        const newLosses = (existing?.losses ?? 0) + (lost ? 1 : 0);
        const newDraws = (existing?.draws ?? 0) + (drew ? 1 : 0);
        const newTotalReps = (existing?.totalReps ?? 0) + player.reps;
        const newStreak = won ? (existing?.streak ?? 0) + 1 : 0;
        const newBestStreak = Math.max(existing?.bestStreak ?? 0, newStreak);
        const rankTitle = getRankTitle(newElo);

        const updatedProfile: UserProfile = {
          uid: player.uid,
          displayName: existing?.displayName ?? player.displayName,
          ...(existing?.email ? { email: existing.email } : {}),
          ...(existing?.photoURL ? { photoURL: existing.photoURL } : {}),
          elo: newElo,
          wins: newWins,
          losses: newLosses,
          draws: newDraws,
          totalReps: newTotalReps,
          streak: newStreak,
          bestStreak: newBestStreak,
          rankTitle,
          createdAt: existing?.createdAt ?? now,
          updatedAt: now,
        };

        fsTx.set(userRef, updatedProfile, { merge: true });

        const leaderboardEntry: Omit<LeaderboardEntry, "rank"> & { rank?: number } = {
          uid: player.uid,
          displayName: updatedProfile.displayName,
          ...(updatedProfile.photoURL ? { photoURL: updatedProfile.photoURL } : {}),
          elo: newElo,
          wins: newWins,
          losses: newLosses,
          totalReps: newTotalReps,
          rankTitle,
        };

        fsTx.set(leaderboardRef, leaderboardEntry, { merge: true });
      });
    })
  );

  return matchResult;
}
