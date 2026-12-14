import {
  addDoc,
  collection,
  doc,
  getDocs,
  increment,
  limit,
  orderBy,
  query,
  setDoc,
  updateDoc,
  where,
} from "firebase/firestore";
import { firestore } from "./firebase";
import type {
  ExerciseType,
  LeaderboardEntry,
  MatchResult,
  UserProfile,
  WorkoutSession,
} from "./types";

/**
 * Save a solo AI Form & Pushup Lab workout session and sync totalReps to user profile.
 */
export async function saveWorkoutSession(params: {
  uid: string;
  exercise: ExerciseType;
  reps: number;
  avgFormScore: number;
  durationSeconds: number;
  aiVerdict?: string;
}): Promise<WorkoutSession> {
  const now = Date.now();
  const payload = {
    uid: params.uid,
    exercise: params.exercise,
    reps: params.reps,
    avgFormScore: params.avgFormScore,
    durationSeconds: params.durationSeconds,
    aiVerdict: params.aiVerdict ?? "",
    createdAt: now,
  };

  const docRef = await addDoc(collection(firestore, "workouts"), payload);

  // Atomically increment totalReps on the user's profile
  const userRef = doc(firestore, "users", params.uid);
  try {
    await updateDoc(userRef, {
      totalReps: increment(params.reps),
      updatedAt: now,
    });
  } catch {
    await setDoc(
      userRef,
      {
        uid: params.uid,
        totalReps: params.reps,
        updatedAt: now,
      },
      { merge: true }
    );
  }

  return { id: docRef.id, ...payload };
}

/**
 * Fetch recent solo workout sessions for a user.
 */
export async function getUserWorkouts(
  uid: string,
  maxItems = 10
): Promise<WorkoutSession[]> {
  try {
    const q = query(
      collection(firestore, "workouts"),
      where("uid", "==", uid),
      orderBy("createdAt", "desc"),
      limit(maxItems)
    );
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<WorkoutSession, "id">) }));
  } catch {
    // Fallback without composite index if needed
    const q = query(
      collection(firestore, "workouts"),
      orderBy("createdAt", "desc"),
      limit(40)
    );
    const snap = await getDocs(q);
    return snap.docs
      .map((d) => ({ id: d.id, ...(d.data() as Omit<WorkoutSession, "id">) }))
      .filter((w) => w.uid === uid)
      .slice(0, maxItems);
  }
}

/**
 * Fetch recent matches for a user.
 */
export async function getUserMatches(
  uid: string,
  maxItems = 10
): Promise<MatchResult[]> {
  const snap = await getDocs(
    query(collection(firestore, "matches"), orderBy("completedAt", "desc"), limit(30))
  );
  return snap.docs
    .map((d) => d.data() as MatchResult)
    .filter((m) => m.players?.some((p) => p.uid === uid))
    .slice(0, maxItems);
}

/**
 * Fetch global leaderboard from Firestore.
 */
export async function getLeaderboard(
  maxItems = 50
): Promise<(LeaderboardEntry & { country?: string })[]> {
  const snap = await getDocs(
    query(collection(firestore, "users"), orderBy("elo", "desc"), limit(maxItems))
  );
  return snap.docs.map((d, idx) => {
    const data = d.data() as UserProfile;
    return {
      uid: data.uid || d.id,
      displayName: data.displayName || "Athlete",
      photoURL: data.photoURL,
      country: data.country || "Global",
      elo: data.elo ?? 1200,
      wins: data.wins ?? 0,
      losses: data.losses ?? 0,
      totalReps: data.totalReps ?? 0,
      rankTitle: data.rankTitle || "Silver Challenger",
      rank: idx + 1,
    };
  });
}
