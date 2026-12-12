import {
  ref,
  set,
  get,
  remove,
  onValue,
  onDisconnect,
  runTransaction,
  serverTimestamp,
  push,
  type Unsubscribe,
} from "firebase/database";
import { database } from "../firebase";
import type { ExerciseType, MatchMode, QueueEntry } from "../types";

export interface MatchFoundPayload {
  roomId: string;
  exercise: ExerciseType;
  mode: MatchMode;
  opponentUid: string;
  opponentName: string;
  createdAt: number;
}

export interface JoinQueueParams {
  uid: string;
  displayName: string;
  elo: number;
  exercise: ExerciseType;
  mode: MatchMode;
  country?: string;
}

const QUEUE_PATH = "matchmaking/queue";
const MATCHED_PATH = "matchmaking/matched";
const DUELS_PATH = "duels";

/**
 * Joins the Firebase RTDB matchmaking queue and attempts to atomically pair
 * with an already-waiting compatible opponent (same exercise & mode).
 * Never creates fake/bot opponents.
 */
export async function joinMatchmakingQueue(
  params: JoinQueueParams
): Promise<{ matched: boolean; roomId?: string }> {
  const { uid, displayName, elo, exercise, mode, country } = params;
  const userQueueRef = ref(database, `${QUEUE_PATH}/${uid}`);
  const userMatchedRef = ref(database, `${MATCHED_PATH}/${uid}`);

  // Clean up any stale matched notification from a previous session
  await remove(userMatchedRef);

  const entry: QueueEntry & { country?: string } = {
    uid,
    displayName,
    elo,
    exercise,
    mode,
    joinedAt: Date.now(),
    ...(country ? { country } : {}),
  };

  // Register onDisconnect so closing the tab removes the player from the queue
  await onDisconnect(userQueueRef).remove();
  await set(userQueueRef, entry);

  // Attempt to find a compatible waiting opponent
  const queueSnap = await get(ref(database, QUEUE_PATH));
  if (!queueSnap.exists()) {
    return { matched: false };
  }

  const allEntries = queueSnap.val() as Record<
    string,
    QueueEntry & { country?: string }
  >;

  // Filter for compatible opponents (different uid, same exercise & mode)
  // Sort by closest ELO, then earliest joinedAt
  const candidates = Object.values(allEntries)
    .filter(
      (c) =>
        c &&
        c.uid !== uid &&
        c.exercise === exercise &&
        c.mode === mode
    )
    .sort((a, b) => {
      const eloDiff = Math.abs(a.elo - elo) - Math.abs(b.elo - elo);
      if (eloDiff !== 0) return eloDiff;
      return a.joinedAt - b.joinedAt;
    });

  for (const opponent of candidates) {
    const opponentQueueRef = ref(database, `${QUEUE_PATH}/${opponent.uid}`);

    // Atomically claim the opponent from the queue
    const txResult = await runTransaction(opponentQueueRef, (current) => {
      if (current === null) {
        // Opponent was already claimed or left
        return;
      }
      return null; // Remove opponent from queue atomically
    });

    if (txResult.committed) {
      // Also remove ourselves from the queue
      await remove(userQueueRef);
      await onDisconnect(userQueueRef).cancel();

      const duelListRef = ref(database, DUELS_PATH);
      const newDuelRef = push(duelListRef);
      const roomId = newDuelRef.key!;
      const duration = mode === "blitz" ? 30 : 60;
      const now = Date.now();

      await set(newDuelRef, {
        id: roomId,
        exercise,
        mode,
        status: "waiting",
        duration,
        createdAt: serverTimestamp(),
        hostUid: opponent.uid,
        participants: {
          [opponent.uid]: {
            uid: opponent.uid,
            username: opponent.displayName,
            country: opponent.country ?? "GL",
            elo: opponent.elo,
            reps: 0,
            formScore: 100,
            connected: true,
            ready: false,
            lastUpdate: now,
          },
          [uid]: {
            uid,
            username: displayName,
            country: country ?? "GL",
            elo,
            reps: 0,
            formScore: 100,
            connected: true,
            ready: false,
            lastUpdate: now,
          },
        },
      });

      // Notify both players via /matchmaking/matched/{uid}
      const payloadForOpponent: MatchFoundPayload = {
        roomId,
        exercise,
        mode,
        opponentUid: uid,
        opponentName: displayName,
        createdAt: now,
      };
      const payloadForSelf: MatchFoundPayload = {
        roomId,
        exercise,
        mode,
        opponentUid: opponent.uid,
        opponentName: opponent.displayName,
        createdAt: now,
      };

      await Promise.all([
        set(ref(database, `${MATCHED_PATH}/${opponent.uid}`), payloadForOpponent),
        set(userMatchedRef, payloadForSelf),
      ]);

      return { matched: true, roomId };
    }
  }

  return { matched: false };
}

/**
 * Listens for a match-found notification on `/matchmaking/matched/{uid}`.
 * Returns an unsubscribe function.
 */
export function listenForMatchFound(
  uid: string,
  onMatchFound: (payload: MatchFoundPayload) => void
): Unsubscribe {
  const matchedRef = ref(database, `${MATCHED_PATH}/${uid}`);
  return onValue(matchedRef, (snapshot) => {
    if (snapshot.exists()) {
      const payload = snapshot.val() as MatchFoundPayload;
      if (payload?.roomId) {
        // Clean up notification node once consumed
        void remove(matchedRef);
        onMatchFound(payload);
      }
    }
  });
}

/**
 * Cancels matchmaking cleanly: removes `/matchmaking/queue/{uid}`,
 * cancels `onDisconnect`, and clears any pending `/matchmaking/matched/{uid}`.
 */
export async function cancelMatchmakingQueue(uid: string): Promise<void> {
  const userQueueRef = ref(database, `${QUEUE_PATH}/${uid}`);
  const userMatchedRef = ref(database, `${MATCHED_PATH}/${uid}`);

  await onDisconnect(userQueueRef).cancel();
  await Promise.all([remove(userQueueRef), remove(userMatchedRef)]);
}
