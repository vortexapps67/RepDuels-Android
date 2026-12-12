import {
  DrawingUtils,
  FilesetResolver,
  NormalizedLandmark,
  PoseLandmarker,
} from "@mediapipe/tasks-vision";

export type PushupState =
  | "UP_POSITION"
  | "DESCENDING"
  | "BOTTOM_POSITION"
  | "ASCENDING"
  | "REP_COMPLETED";

export interface PushupDetectionResult {
  repCount: number;
  state: PushupState;
  elbowAngle: number;
  bodyAlignmentAngle: number;
  confidence: number;
  framingOk: boolean;
  formScore: number;
  feedback: string;
}

const MEDIAPIPE_WASM_URL =
  "https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@latest/wasm";
const POSE_MODEL_URL =
  "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task";

// Landmark indices
const LEFT_SHOULDER = 11;
const RIGHT_SHOULDER = 12;
const LEFT_ELBOW = 13;
const RIGHT_ELBOW = 14;
const LEFT_WRIST = 15;
const RIGHT_WRIST = 16;
const LEFT_HIP = 23;
const RIGHT_HIP = 24;
const LEFT_ANKLE = 27;
const RIGHT_ANKLE = 28;

// Thresholds
const MIN_VISIBILITY = 0.5;
const UP_ANGLE_THRESHOLD = 155;
const DESCEND_START_THRESHOLD = 145;
const BOTTOM_ANGLE_THRESHOLD = 100;
const ASCEND_START_THRESHOLD = 110;
const MIN_BODY_ALIGNMENT_ANGLE = 145;
const MIN_MOVEMENT_ROM = 35; // Minimum range of motion in degrees
const MIN_REP_INTERVAL_MS = 450; // Debounce between reps
const SMOOTHING_ALPHA = 0.35; // EMA smoothing factor
const FRAMING_MARGIN = 0.02;

function calculateAngle(
  a: NormalizedLandmark,
  b: NormalizedLandmark,
  c: NormalizedLandmark
): number {
  const radians =
    Math.atan2(c.y - b.y, c.x - b.x) - Math.atan2(a.y - b.y, a.x - b.x);
  let angle = Math.abs((radians * 180.0) / Math.PI);
  if (angle > 180.0) {
    angle = 360.0 - angle;
  }
  return angle;
}

function isWithinFrame(lm: NormalizedLandmark): boolean {
  return (
    lm.x >= FRAMING_MARGIN &&
    lm.x <= 1 - FRAMING_MARGIN &&
    lm.y >= FRAMING_MARGIN &&
    lm.y <= 1 - FRAMING_MARGIN
  );
}

export class PushupDetector {
  private landmarker: PoseLandmarker | null = null;
  private state: PushupState = "UP_POSITION";
  private repCount = 0;
  private smoothedElbowAngle = 180;
  private smoothedAlignmentAngle = 180;
  private hasSmoothedSample = false;

  private peakUpAngle = 180;
  private lowestBottomAngle = 180;
  private lastRepTimestamp = 0;
  private repCountedInCycle = false;
  private formScores: number[] = [];

  async initialize(): Promise<void> {
    if (this.landmarker) return;

    const vision = await FilesetResolver.forVisionTasks(MEDIAPIPE_WASM_URL);
    this.landmarker = await PoseLandmarker.createFromOptions(vision, {
      baseOptions: {
        modelAssetPath: POSE_MODEL_URL,
        delegate: "GPU",
      },
      runningMode: "VIDEO",
      numPoses: 1,
      minPoseDetectionConfidence: 0.5,
      minPosePresenceConfidence: 0.5,
      minTrackingConfidence: 0.5,
    });
  }

  reset(): void {
    this.state = "UP_POSITION";
    this.repCount = 0;
    this.smoothedElbowAngle = 180;
    this.smoothedAlignmentAngle = 180;
    this.hasSmoothedSample = false;
    this.peakUpAngle = 180;
    this.lowestBottomAngle = 180;
    this.lastRepTimestamp = 0;
    this.repCountedInCycle = false;
    this.formScores = [];
  }

  dispose(): void {
    if (this.landmarker) {
      this.landmarker.close();
      this.landmarker = null;
    }
  }

  detectFrame(
    video: HTMLVideoElement,
    canvas: HTMLCanvasElement | null,
    timestampMs: number
  ): PushupDetectionResult {
    if (!this.landmarker || video.readyState < 2) {
      return this.buildResult(180, 180, 0, false, "Initializing pose model...");
    }

    const result = this.landmarker.detectForVideo(video, timestampMs);
    const landmarks = result.landmarks?.[0];

    if (canvas) {
      this.drawOverlay(canvas, video, landmarks);
    }

    if (!landmarks || landmarks.length < 29) {
      return this.buildResult(
        this.smoothedElbowAngle,
        this.smoothedAlignmentAngle,
        0,
        false,
        "Step into frame so your full body is visible"
      );
    }

    // Pick the side with higher average visibility
    const leftIndices = [
      LEFT_SHOULDER,
      LEFT_ELBOW,
      LEFT_WRIST,
      LEFT_HIP,
      LEFT_ANKLE,
    ];
    const rightIndices = [
      RIGHT_SHOULDER,
      RIGHT_ELBOW,
      RIGHT_WRIST,
      RIGHT_HIP,
      RIGHT_ANKLE,
    ];

    const avgVisibility = (indices: number[]) =>
      indices.reduce((sum, idx) => sum + (landmarks[idx]?.visibility ?? 0), 0) /
      indices.length;

    const leftVis = avgVisibility(leftIndices);
    const rightVis = avgVisibility(rightIndices);
    const useLeft = leftVis >= rightVis;
    const activeIndices = useLeft ? leftIndices : rightIndices;
    const confidence = Math.max(leftVis, rightVis);

    const [shoulderIdx, elbowIdx, wristIdx, hipIdx, ankleIdx] = activeIndices;
    const shoulder = landmarks[shoulderIdx];
    const elbow = landmarks[elbowIdx];
    const wrist = landmarks[wristIdx];
    const hip = landmarks[hipIdx];
    const ankle = landmarks[ankleIdx];

    const framingOk =
      confidence >= MIN_VISIBILITY &&
      isWithinFrame(shoulder) &&
      isWithinFrame(elbow) &&
      isWithinFrame(wrist) &&
      isWithinFrame(hip) &&
      isWithinFrame(ankle);

    if (confidence < MIN_VISIBILITY) {
      return this.buildResult(
        this.smoothedElbowAngle,
        this.smoothedAlignmentAngle,
        confidence,
        false,
        "Low visibility — improve lighting or camera angle"
      );
    }

    if (!framingOk) {
      return this.buildResult(
        this.smoothedElbowAngle,
        this.smoothedAlignmentAngle,
        confidence,
        false,
        "Adjust camera so head-to-ankles are inside frame"
      );
    }

    const rawElbowAngle = calculateAngle(shoulder, elbow, wrist);
    const rawAlignmentAngle = calculateAngle(shoulder, hip, ankle);

    if (!this.hasSmoothedSample) {
      this.smoothedElbowAngle = rawElbowAngle;
      this.smoothedAlignmentAngle = rawAlignmentAngle;
      this.hasSmoothedSample = true;
    } else {
      this.smoothedElbowAngle =
        SMOOTHING_ALPHA * rawElbowAngle +
        (1 - SMOOTHING_ALPHA) * this.smoothedElbowAngle;
      this.smoothedAlignmentAngle =
        SMOOTHING_ALPHA * rawAlignmentAngle +
        (1 - SMOOTHING_ALPHA) * this.smoothedAlignmentAngle;
    }

    const elbowAngle = this.smoothedElbowAngle;
    const alignmentAngle = this.smoothedAlignmentAngle;

    // Body alignment check: reject invalid posture
    if (alignmentAngle < MIN_BODY_ALIGNMENT_ANGLE) {
      if (this.state !== "UP_POSITION") {
        this.state = "UP_POSITION";
        this.repCountedInCycle = false;
      }
      return this.buildResult(
        elbowAngle,
        alignmentAngle,
        confidence,
        framingOk,
        "Keep your body straight (plank alignment)"
      );
    }

    // 5-state machine
    let feedback = "Good form";
    if (this.state === "REP_COMPLETED") {
      this.state = "UP_POSITION";
      this.repCountedInCycle = false;
    }

    switch (this.state) {
      case "UP_POSITION": {
        this.peakUpAngle = Math.max(this.peakUpAngle, elbowAngle);
        this.lowestBottomAngle = 180;
        this.repCountedInCycle = false;
        if (elbowAngle < DESCEND_START_THRESHOLD) {
          this.state = "DESCENDING";
          feedback = "Lowering...";
        } else {
          feedback = "Ready — lower your chest";
        }
        break;
      }

      case "DESCENDING": {
        this.lowestBottomAngle = Math.min(this.lowestBottomAngle, elbowAngle);
        if (elbowAngle <= BOTTOM_ANGLE_THRESHOLD) {
          this.state = "BOTTOM_POSITION";
          feedback = "Hold — push back up";
        } else if (elbowAngle >= UP_ANGLE_THRESHOLD) {
          // Aborted rep before reaching bottom
          this.state = "UP_POSITION";
          feedback = "Go lower for a full rep";
        } else {
          feedback = "Keep lowering...";
        }
        break;
      }

      case "BOTTOM_POSITION": {
        this.lowestBottomAngle = Math.min(this.lowestBottomAngle, elbowAngle);
        if (elbowAngle > ASCEND_START_THRESHOLD) {
          this.state = "ASCENDING";
          feedback = "Pushing up...";
        } else {
          feedback = "Push up!";
        }
        break;
      }

      case "ASCENDING": {
        if (elbowAngle >= UP_ANGLE_THRESHOLD) {
          const rom = this.peakUpAngle - this.lowestBottomAngle;
          const now = timestampMs || performance.now();
          const debounced = now - this.lastRepTimestamp >= MIN_REP_INTERVAL_MS;

          if (!this.repCountedInCycle && rom >= MIN_MOVEMENT_ROM && debounced) {
            this.repCount += 1;
            this.repCountedInCycle = true;
            this.lastRepTimestamp = now;
            this.state = "REP_COMPLETED";

            const depthScore = Math.min(
              100,
              Math.max(60, Math.round(((180 - this.lowestBottomAngle) / 90) * 100))
            );
            const alignScore = Math.min(
              100,
              Math.max(60, Math.round((alignmentAngle / 180) * 100))
            );
            this.formScores.push(Math.round((depthScore + alignScore) / 2));
            feedback = `Rep ${this.repCount} counted!`;
          } else {
            this.state = "UP_POSITION";
            feedback = "Rep rejected — incomplete range of motion";
          }
          this.peakUpAngle = elbowAngle;
          this.lowestBottomAngle = 180;
        } else {
          feedback = "Lock out at the top";
        }
        break;
      }
    }

    return this.buildResult(
      elbowAngle,
      alignmentAngle,
      confidence,
      framingOk,
      feedback
    );
  }

  private drawOverlay(
    canvas: HTMLCanvasElement,
    video: HTMLVideoElement,
    landmarks?: NormalizedLandmark[]
  ): void {
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    if (
      canvas.width !== video.videoWidth ||
      canvas.height !== video.videoHeight
    ) {
      canvas.width = video.videoWidth || 640;
      canvas.height = video.videoHeight || 480;
    }

    ctx.clearRect(0, 0, canvas.width, canvas.height);

    if (!landmarks) return;

    const drawingUtils = new DrawingUtils(ctx);
    drawingUtils.drawConnectors(landmarks, PoseLandmarker.POSE_CONNECTIONS, {
      color: "#22d3ee",
      lineWidth: 3,
    });
    drawingUtils.drawLandmarks(landmarks, {
      color: "#f43f5e",
      lineWidth: 1.5,
      radius: 4,
    });
  }

  private buildResult(
    elbowAngle: number,
    bodyAlignmentAngle: number,
    confidence: number,
    framingOk: boolean,
    feedback: string
  ): PushupDetectionResult {
    const avgFormScore =
      this.formScores.length > 0
        ? Math.round(
            this.formScores.reduce((a, b) => a + b, 0) / this.formScores.length
          )
        : 100;

    return {
      repCount: this.repCount,
      state: this.state,
      elbowAngle: Math.round(elbowAngle),
      bodyAlignmentAngle: Math.round(bodyAlignmentAngle),
      confidence: Number(confidence.toFixed(2)),
      framingOk,
      formScore: avgFormScore,
      feedback,
    };
  }
}
