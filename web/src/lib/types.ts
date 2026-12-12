export type ExerciseType = "pushups" | "squats" | "situps" | "jumping_jacks";

export type MatchMode = "ranked" | "casual" | "blitz" | "training";

export interface UserProfile {
  uid: string;
  displayName: string;
  email?: string;
  photoURL?: string;
  elo: number;
  wins: number;
  losses: number;
  draws: number;
  totalReps: number;
  streak: number;
  bestStreak: number;
  rankTitle: string;
  createdAt: number;
  updatedAt: number;
}

export interface MatchParticipant {
  uid: string;
  displayName: string;
  photoURL?: string;
  elo: number;
  reps: number;
  formScore: number;
  ready: boolean;
  connected: boolean;
}

export interface MatchRoom {
  id: string;
  exercise: ExerciseType;
  mode: MatchMode;
  status: "waiting" | "countdown" | "active" | "completed" | "cancelled";
  durationSeconds: number;
  createdAt: number;
  startedAt?: number;
  endedAt?: number;
  hostUid: string;
  participants: Record<string, MatchParticipant>;
}

export interface MatchResult {
  matchId: string;
  exercise: ExerciseType;
  mode: MatchMode;
  winnerUid: string | "draw";
  durationSeconds: number;
  completedAt: number;
  players: {
    uid: string;
    displayName: string;
    reps: number;
    formScore: number;
    eloBefore: number;
    eloAfter: number;
    eloDelta: number;
  }[];
}

export interface LeaderboardEntry {
  uid: string;
  displayName: string;
  photoURL?: string;
  elo: number;
  wins: number;
  losses: number;
  totalReps: number;
  rankTitle: string;
  rank: number;
}

export interface QueueEntry {
  uid: string;
  displayName: string;
  elo: number;
  exercise: ExerciseType;
  mode: MatchMode;
  joinedAt: number;
}

export interface Achievement {
  id: string;
  title: string;
  description: string;
  icon: string;
  unlockedAt?: number;
  progress: number;
  target: number;
}
