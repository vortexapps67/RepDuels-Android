"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { PushupDetector, PushupState } from "@/lib/cv/pushupDetector";

export type PushupDetectorErrorCode =
  | "CAMERA_DENIED"
  | "NO_CAMERA"
  | "MEDIAPIPE_LOAD_FAILED"
  | "UNKNOWN";

export interface PushupDetectorError {
  code: PushupDetectorErrorCode;
  message: string;
}

export interface UsePushupDetectorReturn {
  videoRef: React.RefObject<HTMLVideoElement | null>;
  canvasRef: React.RefObject<HTMLCanvasElement | null>;
  repCount: number;
  state: PushupState;
  confidence: number;
  framingOk: boolean;
  error: PushupDetectorError | null;
  isReady: boolean;
  start: () => Promise<void>;
  stop: () => void;
  reset: () => void;
}

export function usePushupDetector(): UsePushupDetectorReturn {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  const detectorRef = useRef<PushupDetector | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const rafRef = useRef<number | null>(null);
  const runningRef = useRef(false);
  const lastVideoTimeRef = useRef(-1);

  const [repCount, setRepCount] = useState(0);
  const [state, setState] = useState<PushupState>("UP_POSITION");
  const [confidence, setConfidence] = useState(0);
  const [framingOk, setFramingOk] = useState(false);
  const [error, setError] = useState<PushupDetectorError | null>(null);
  const [isReady, setIsReady] = useState(false);

  const stop = useCallback(() => {
    runningRef.current = false;
    if (rafRef.current !== null) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
    lastVideoTimeRef.current = -1;
  }, []);

  const reset = useCallback(() => {
    detectorRef.current?.reset();
    setRepCount(0);
    setState("UP_POSITION");
    setConfidence(0);
    setFramingOk(false);
  }, []);

  const start = useCallback(async () => {
    setError(null);
    setIsReady(false);

    if (!navigator?.mediaDevices?.getUserMedia) {
      setError({
        code: "NO_CAMERA",
        message: "Camera API is not supported in this browser.",
      });
      return;
    }

    // Initialize MediaPipe PoseLandmarker
    try {
      if (!detectorRef.current) {
        detectorRef.current = new PushupDetector();
      }
      await detectorRef.current.initialize();
    } catch (err) {
      setError({
        code: "MEDIAPIPE_LOAD_FAILED",
        message:
          err instanceof Error
            ? `Failed to load MediaPipe Pose model: ${err.message}`
            : "Failed to load MediaPipe Pose model.",
      });
      return;
    }

    // Request camera stream
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: "user",
          width: { ideal: 1280 },
          height: { ideal: 720 },
        },
        audio: false,
      });
      streamRef.current = stream;

      const video = videoRef.current;
      if (video) {
        video.srcObject = stream;
        await video.play();
      }
    } catch (err) {
      const domErr = err as DOMException;
      if (
        domErr?.name === "NotAllowedError" ||
        domErr?.name === "PermissionDeniedError"
      ) {
        setError({
          code: "CAMERA_DENIED",
          message: "Camera permission was denied. Please allow camera access.",
        });
      } else if (
        domErr?.name === "NotFoundError" ||
        domErr?.name === "DevicesNotFoundError"
      ) {
        setError({
          code: "NO_CAMERA",
          message: "No camera device was found.",
        });
      } else {
        setError({
          code: "UNKNOWN",
          message:
            err instanceof Error ? err.message : "Failed to access camera.",
        });
      }
      return;
    }

    setIsReady(true);
    runningRef.current = true;

    const loop = () => {
      if (!runningRef.current) return;

      const video = videoRef.current;
      const detector = detectorRef.current;

      if (video && detector && video.readyState >= 2) {
        if (video.currentTime !== lastVideoTimeRef.current) {
          lastVideoTimeRef.current = video.currentTime;
          const res = detector.detectFrame(
            video,
            canvasRef.current,
            performance.now()
          );
          setRepCount(res.repCount);
          setState(res.state);
          setConfidence(res.confidence);
          setFramingOk(res.framingOk);
        }
      }

      rafRef.current = requestAnimationFrame(loop);
    };

    rafRef.current = requestAnimationFrame(loop);
  }, []);

  useEffect(() => {
    return () => {
      stop();
      detectorRef.current?.dispose();
      detectorRef.current = null;
    };
  }, [stop]);

  return {
    videoRef,
    canvasRef,
    repCount,
    state,
    confidence,
    framingOk,
    error,
    isReady,
    start,
    stop,
    reset,
  };
}
