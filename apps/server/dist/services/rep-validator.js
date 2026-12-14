"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.validateRepSubmission = validateRepSubmission;
const shared_1 = require("@repduel/shared");
const REQUIRED_SEQUENCE = ["DESCENDING", "BOTTOM_POSITION", "ASCENDING", "REP_COMPLETED"];
function validateRepSubmission(rawPayload, state, serverNowMs = Date.now()) {
    const parsed = shared_1.RepSubmissionSchema.safeParse(rawPayload);
    if (!parsed.success) {
        return { valid: false, reason: "Malformed repetition telemetry" };
    }
    const payload = parsed.data;
    // 1. Ensure match is within active time window (+1.5s network grace)
    if (serverNowMs < state.matchStartTimestampMs - 500) {
        return { valid: false, reason: "Match has not started yet" };
    }
    if (serverNowMs > state.matchStartTimestampMs + state.matchDurationMs + 1500) {
        return { valid: false, reason: "Match time window expired" };
    }
    // 2. Monotonic rep number check (prevent replay/duplicate submission)
    if (payload.repNumber !== state.acceptedReps + 1) {
        return {
            valid: false,
            reason: `Expected rep #${state.acceptedReps + 1}, received #${payload.repNumber}`,
        };
    }
    // 3. Minimum inter-rep interval (server-side clock + client timestamp check)
    if (state.lastAcceptedTimestampMs > 0) {
        const serverDelta = serverNowMs - state.lastAcceptedTimestampMs;
        if (serverDelta < shared_1.DEFAULT_MATCH_RULES.minRepIntervalMs) {
            return { valid: false, reason: "Repetition cadence exceeds human threshold" };
        }
    }
    // 4. Biomechanical range-of-motion check
    // Bottom elbow angle must be <= 105 deg and top extension >= 145 deg
    if (payload.minElbowAngle > 105) {
        return { valid: false, reason: "Insufficient elbow flexion depth" };
    }
    if (payload.maxElbowAngle < 145) {
        return { valid: false, reason: "Incomplete arm extension at top" };
    }
    if (payload.maxElbowAngle - payload.minElbowAngle < 45) {
        return { valid: false, reason: "Insufficient range of motion" };
    }
    // 5. Landmark visibility & body alignment threshold
    if (payload.avgVisibility < 0.45) {
        return { valid: false, reason: "Low landmark visibility confidence" };
    }
    if (payload.alignmentScore < 0.5) {
        return { valid: false, reason: "Body alignment outside valid plank tolerance" };
    }
    // 6. State machine sequence verification
    let seqIdx = 0;
    for (const s of payload.stateSequence) {
        if (s === REQUIRED_SEQUENCE[seqIdx]) {
            seqIdx++;
            if (seqIdx === REQUIRED_SEQUENCE.length)
                break;
        }
    }
    if (seqIdx < REQUIRED_SEQUENCE.length) {
        return { valid: false, reason: "Incomplete push-up state transition cycle" };
    }
    return { valid: true };
}
