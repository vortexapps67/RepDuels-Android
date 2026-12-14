import { ChallengeMode, MatchStateSnapshot, PlayerPublicProfile, PushUpState, RepSubmissionPayload } from "./match";
export interface QueueJoinPayload {
    mode: ChallengeMode;
    durationSeconds?: number;
}
export interface MatchFoundPayload {
    matchId: string;
    mode: ChallengeMode;
    durationSeconds: number;
    opponent: PlayerPublicProfile;
    initiatorId: string;
}
export interface SessionDescriptionData {
    type: "offer" | "answer" | "pranswer" | "rollback";
    sdp?: string;
}
export interface IceCandidateData {
    candidate?: string;
    sdpMid?: string | null;
    sdpMLineIndex?: number | null;
    usernameFragment?: string | null;
}
export interface WebRTCSignalPayload {
    matchId: string;
    targetUserId: string;
    fromUserId?: string;
    type: "offer" | "answer" | "ice-candidate";
    sdp?: SessionDescriptionData;
    candidate?: IceCandidateData;
}
export interface TelemetryUpdatePayload {
    matchId: string;
    poseState: PushUpState;
    confidence: number;
    cameraReady: boolean;
}
export interface ServerToClientEvents {
    "queue:joined": (data: {
        position: number;
        estimatedWaitSeconds: number;
        mode: ChallengeMode;
    }) => void;
    "queue:cancelled": () => void;
    "queue:error": (data: {
        message: string;
    }) => void;
    "match:found": (data: MatchFoundPayload) => void;
    "match:state": (data: MatchStateSnapshot) => void;
    "match:countdown": (data: {
        matchId: string;
        secondsRemaining: number;
    }) => void;
    "match:tick": (data: {
        matchId: string;
        secondsRemaining: number;
    }) => void;
    "match:rep_accepted": (data: {
        matchId: string;
        userId: string;
        totalReps: number;
    }) => void;
    "match:rep_rejected": (data: {
        matchId: string;
        reason: string;
    }) => void;
    "match:completed": (data: MatchStateSnapshot) => void;
    "match:opponent_disconnected": (data: {
        matchId: string;
        userId: string;
        graceSeconds: number;
    }) => void;
    "match:opponent_reconnected": (data: {
        matchId: string;
        userId: string;
    }) => void;
    "match:error": (data: {
        message: string;
    }) => void;
    "webrtc:signal": (data: WebRTCSignalPayload) => void;
    "rematch:requested": (data: {
        matchId: string;
        fromUserId: string;
        fromUsername: string;
    }) => void;
    "rematch:accepted": (data: {
        newMatchId: string;
    }) => void;
}
export interface ClientToServerEvents {
    "queue:join": (data: QueueJoinPayload) => void;
    "queue:leave": () => void;
    "match:join": (data: {
        matchId: string;
    }) => void;
    "match:ready": (data: {
        matchId: string;
        cameraReady: boolean;
    }) => void;
    "match:telemetry": (data: TelemetryUpdatePayload) => void;
    "match:rep": (data: RepSubmissionPayload) => void;
    "match:forfeit": (data: {
        matchId: string;
    }) => void;
    "webrtc:signal": (data: WebRTCSignalPayload) => void;
    "rematch:request": (data: {
        matchId: string;
    }) => void;
    "rematch:accept": (data: {
        matchId: string;
    }) => void;
}
