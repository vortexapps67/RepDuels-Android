export type ChallengeMode = "PUSH_UP_DUEL";
export type MatchStatus = "WAITING" | "COUNTDOWN" | "ACTIVE" | "COMPLETED" | "CANCELLED" | "FORFEITED";
export type PushUpState = "UP_POSITION" | "DESCENDING" | "BOTTOM_POSITION" | "ASCENDING" | "REP_COMPLETED";
export interface MatchRules {
    mode: ChallengeMode;
    countdownSeconds: number;
    durationSeconds: number;
    maxParticipants: 2;
    minRepIntervalMs: number;
    disconnectGraceSeconds: number;
}
export declare const DEFAULT_MATCH_RULES: MatchRules;
export interface PlayerPublicProfile {
    id: string;
    username: string;
    country: string;
    avatarUrl: string | null;
    elo: number;
    rankTitle: string;
    totalMatches: number;
    wins: number;
    losses: number;
    draws: number;
    totalReps: number;
}
export interface RepSubmissionPayload {
    matchId: string;
    repNumber: number;
    timestampMs: number;
    durationMs: number;
    minElbowAngle: number;
    maxElbowAngle: number;
    avgVisibility: number;
    alignmentScore: number;
    stateSequence: PushUpState[];
}
export interface DuelParticipantState {
    userId: string;
    username: string;
    country: string;
    avatarUrl: string | null;
    reps: number;
    rejectedReps: number;
    ready: boolean;
    cameraReady: boolean;
    connected: boolean;
    poseState: PushUpState;
    confidence: number;
}
export interface MatchStateSnapshot {
    matchId: string;
    mode: ChallengeMode;
    status: MatchStatus;
    countdownRemaining: number;
    timeRemaining: number;
    durationSeconds: number;
    participants: [DuelParticipantState, DuelParticipantState] | DuelParticipantState[];
    winnerId: string | null;
    isDraw: boolean;
    endReason?: "TIME_UP" | "DISCONNECT_FORFEIT" | "MUTUAL_EXIT" | "CANCELLED";
}
