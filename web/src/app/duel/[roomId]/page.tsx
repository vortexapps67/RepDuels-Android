"use client";

import { Suspense, useEffect, useMemo, useRef, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { onAuthStateChanged, type User } from "firebase/auth";
import {
  Camera,
  CameraOff,
  Check,
  LogOut,
  Radio,
  ShieldAlert,
  Sparkles,
  Wifi,
  WifiOff,
  Loader2,
} from "lucide-react";
import { auth } from "@/lib/firebase";
import { usePushupDetector } from "@/hooks/usePushupDetector";
import {
  activateDuelIfReady,
  completeDuelAndPersist,
  computeDuelTimers,
  connectToDuelRoom,
  setPlayerReady,
  subscribeDuelRoom,
  subscribeServerTimeOffset,
  syncRepCount,
  type DuelParticipant,
  type DuelRoomState,
} from "@/lib/multiplayer/duelRoom";
import {
  createWebRTCSession,
  type PeerConnectionState,
  type WebRTCSession,
} from "@/lib/multiplayer/webrtc";

function getCountryFlag(country?: string): string {
  if (!country) return "🌐";
  const code = country.trim().toUpperCase();
  if (code.length !== 2) return "🌐";
  const codePoints = [...code].map((c) => 127397 + c.charCodeAt(0));
  return String.fromCodePoint(...codePoints);
}

function DuelArenaContent() {
  const params = useParams<{ roomId: string }>();
  const router = useRouter();
  const roomId = params?.roomId;

  const [user, setUser] = useState<User | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [room, setRoom] = useState<DuelRoomState | null>(null);
  const [serverOffsetMs, setServerOffsetMs] = useState(0);
  const [countdownRemaining, setCountdownRemaining] = useState(5);
  const [matchRemaining, setMatchRemaining] = useState(60);
  const [rtcState, setRtcState] = useState<PeerConnectionState>("new");
  const [readyLoading, setReadyLoading] = useState(false);

  const remoteVideoRef = useRef<HTMLVideoElement | null>(null);
  const rtcSessionRef = useRef<WebRTCSession | null>(null);
  const lastSyncedRepsRef = useRef(0);
  const finishedHandledRef = useRef(false);

  const {
    videoRef,
    canvasRef,
    repCount,
    state: poseState,
    confidence,
    framingOk,
    error: cameraError,
    isReady: cameraReady,
    start: startCamera,
    stop: stopCamera,
  } = usePushupDetector();

  // Auth listener
  useEffect(() => {
    const unsub = onAuthStateChanged(auth, (u) => {
      setUser(u);
      setAuthLoading(false);
    });
    return () => unsub();
  }, []);

  // Start camera & MediaPipe pose detector on mount
  useEffect(() => {
    void startCamera();
    return () => {
      stopCamera();
    };
  }, [startCamera, stopCamera]);

  // Subscribe to Firebase server time offset & duel room
  useEffect(() => {
    if (!roomId) return;
    const unsubOffset = subscribeServerTimeOffset((offset) => {
      setServerOffsetMs(offset);
    });
    const unsubRoom = subscribeDuelRoom(roomId, (roomState) => {
      setRoom(roomState);
    });
    return () => {
      unsubOffset();
      unsubRoom();
    };
  }, [roomId]);

  // Connect presence to duel room
  useEffect(() => {
    if (!roomId || !user) return;
    let disconnectFn: (() => Promise<void>) | null = null;
    let mounted = true;

    void connectToDuelRoom(roomId, user.uid).then((fn) => {
      if (mounted) {
        disconnectFn = fn;
      } else {
        void fn();
      }
    });

    return () => {
      mounted = false;
      if (disconnectFn) {
        void disconnectFn();
      }
    };
  }, [roomId, user]);

  const participants = useMemo(() => {
    if (!room?.participants) return { me: null, opponent: null };
    const list = Object.values(room.participants);
    const me: DuelParticipant | null =
      list.find((p) => p.uid === user?.uid) ?? null;
    const opponent: DuelParticipant | null =
      list.find((p) => p.uid !== user?.uid) ?? null;
    return { me, opponent };
  }, [room, user?.uid]);

  // Initialize WebRTC P2P video once local camera stream & opponent are ready
  useEffect(() => {
    if (
      !roomId ||
      !user ||
      !participants.opponent ||
      !cameraReady ||
      !videoRef.current?.srcObject ||
      rtcSessionRef.current
    ) {
      return;
    }

    const localStream = videoRef.current.srcObject as MediaStream;
    const session = createWebRTCSession(
      roomId,
      user.uid,
      participants.opponent.uid,
      localStream,
      {
        onRemoteStream: (remoteStream) => {
          if (remoteVideoRef.current) {
            remoteVideoRef.current.srcObject = remoteStream;
          }
        },
        onConnectionStateChange: (state) => {
          setRtcState(state);
        },
      }
    );

    rtcSessionRef.current = session;

    // Host initiates the WebRTC offer
    if (room?.hostUid === user.uid) {
      void session.startAsOfferer();
    }

    return () => {
      void session.cleanup();
      rtcSessionRef.current = null;
    };
  }, [
    roomId,
    user,
    participants.opponent,
    cameraReady,
    videoRef,
    room?.hostUid,
  ]);

  // Timer tick for countdown & active match
  useEffect(() => {
    if (!room || !roomId) return;

    const tick = () => {
      const { countdownRemaining: cd, matchRemaining: mr } = computeDuelTimers(
        room,
        serverOffsetMs
      );
      setCountdownRemaining(cd);
      setMatchRemaining(mr);

      if (room.status === "countdown" && cd === 0) {
        void activateDuelIfReady(roomId, serverOffsetMs);
      }

      if (
        room.status === "active" &&
        mr === 0 &&
        !finishedHandledRef.current
      ) {
        finishedHandledRef.current = true;
        void completeDuelAndPersist(roomId, serverOffsetMs).then(() => {
          router.push(`/results/${roomId}`);
        });
      }
    };

    tick();
    const interval = setInterval(tick, 250);
    return () => clearInterval(interval);
  }, [room, roomId, serverOffsetMs, router]);

  // Navigate to results if room status becomes finished
  useEffect(() => {
    if (room?.status === "finished" && roomId && !finishedHandledRef.current) {
      finishedHandledRef.current = true;
      void completeDuelAndPersist(roomId, serverOffsetMs).then(() => {
        router.push(`/results/${roomId}`);
      });
    }
  }, [room?.status, roomId, serverOffsetMs, router]);

  // Sync live reps to Firebase RTDB during active match
  useEffect(() => {
    if (
      !roomId ||
      !user ||
      room?.status !== "active" ||
      repCount <= lastSyncedRepsRef.current
    ) {
      return;
    }

    lastSyncedRepsRef.current = repCount;
    const formScore = Math.round(confidence * 100);
    void syncRepCount(roomId, user.uid, repCount, formScore, serverOffsetMs);
  }, [repCount, room?.status, roomId, user, confidence, serverOffsetMs]);

  const handleReady = async () => {
    if (!roomId || !user || !participants.me) return;
    setReadyLoading(true);
    try {
      await setPlayerReady(
        roomId,
        user.uid,
        !participants.me.ready,
        serverOffsetMs
      );
    } finally {
      setReadyLoading(false);
    }
  };

  const handleForfeit = async () => {
    if (!roomId) {
      router.push("/dashboard");
      return;
    }
    stopCamera();
    if (rtcSessionRef.current) {
      await rtcSessionRef.current.cleanup();
      rtcSessionRef.current = null;
    }
    await completeDuelAndPersist(roomId, serverOffsetMs);
    router.push(`/results/${roomId}`);
  };

  if (authLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[var(--espresso)] text-[var(--on-espresso)]">
        <Loader2 className="h-8 w-8 animate-spin text-[var(--primary)]" />
      </div>
    );
  }

  const formatTimer = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${s.toString().padStart(2, "0")}`;
  };

  const confidencePct = Math.round(confidence * 100);

  return (
    <div className="flex min-h-screen flex-col bg-[var(--espresso)] text-[var(--on-espresso)]">
      {/* Top Status & Center Timer Bar */}
      <header className="relative z-20 flex items-center justify-between border-b border-[var(--espresso-border)] bg-[var(--espresso-surface)]/90 px-4 py-3 backdrop-blur-md sm:px-6">
        <div className="flex items-center gap-2">
          <span className="h-2.5 w-2.5 rounded-full bg-[var(--primary)] animate-pulse" />
          <span className="font-mono text-xs font-bold uppercase tracking-widest text-[var(--on-espresso)]/80">
            {room?.mode ?? "Ranked"} · Push-Ups
          </span>
        </div>

        {/* Center VS / Countdown / Match Timer */}
        <div className="flex items-center gap-3">
          {room?.status === "countdown" ? (
            <div className="rounded-full bg-[var(--primary)] px-5 py-1.5 font-mono text-lg font-black tabular-nums text-[var(--on-primary)] shadow-lg">
              STARTING IN {countdownRemaining}
            </div>
          ) : room?.status === "active" ? (
            <div className="rounded-full border border-[var(--primary)]/50 bg-[var(--primary)]/15 px-5 py-1.5 font-mono text-lg font-black tabular-nums text-[var(--on-espresso)]">
              {formatTimer(matchRemaining)}
            </div>
          ) : (
            <div className="rounded-full border border-[var(--espresso-border)] bg-[var(--espresso)] px-4 py-1 font-mono text-xs font-bold uppercase tracking-widest text-[var(--ochre)]">
              {room?.status === "finished" ? "Match Complete" : "Waiting for Ready"}
            </div>
          )}
        </div>

        <button
          type="button"
          onClick={handleForfeit}
          className="inline-flex items-center gap-1.5 rounded-full border border-[var(--espresso-border)] px-3.5 py-1.5 text-xs font-bold uppercase tracking-wider text-[var(--on-espresso)]/80 transition hover:border-[var(--error)] hover:bg-[var(--error)]/15 hover:text-[var(--error)]"
        >
          <LogOut className="h-3.5 w-3.5" />
          <span className="hidden sm:inline">Exit / Forfeit</span>
        </button>
      </header>

      {/* Flagship Split-Screen Arena */}
      <main className="relative grid flex-1 grid-cols-1 gap-3 p-3 lg:grid-cols-2 lg:gap-4 lg:p-4">
        {/* Center VS Badge (Desktop) */}
        <div className="pointer-events-none absolute left-1/2 top-1/2 z-20 hidden -translate-x-1/2 -translate-y-1/2 lg:flex">
          <div className="flex h-14 w-14 items-center justify-center rounded-full border-2 border-[var(--primary)] bg-[var(--espresso)] font-serif text-xl font-black italic text-[var(--primary)] shadow-2xl">
            VS
          </div>
        </div>

        {/* LEFT / TOP: Current User Camera + MediaPipe Skeleton */}
        <section className="relative flex min-h-[300px] flex-col overflow-hidden rounded-3xl border border-[var(--espresso-border)] bg-[var(--espresso-surface)] shadow-2xl">
          <div className="relative flex-1 bg-black">
            <video
              ref={videoRef}
              autoPlay
              playsInline
              muted
              className="h-full w-full -scale-x-100 object-cover"
            />
            <canvas
              ref={canvasRef}
              className="pointer-events-none absolute inset-0 h-full w-full -scale-x-100 object-cover"
            />

            {cameraError && (
              <div className="absolute inset-0 flex flex-col items-center justify-center bg-black/80 p-6 text-center">
                <CameraOff className="mb-3 h-10 w-10 text-[var(--error)]" />
                <p className="font-serif text-lg font-bold">Camera Unavailable</p>
                <p className="mt-1 max-w-xs text-xs text-[var(--on-espresso)]/70">
                  {cameraError.message}
                </p>
              </div>
            )}

            {/* Top-left Player Info */}
            <div className="absolute left-4 top-4 flex items-center gap-2.5 rounded-full border border-white/15 bg-black/60 px-3.5 py-1.5 backdrop-blur-md">
              <span className="text-base">
                {getCountryFlag(participants.me?.country)}
              </span>
              <span className="text-sm font-bold">
                {participants.me?.username || user?.displayName || "You"}
              </span>
              <span className="rounded-full bg-[var(--primary)] px-2 py-0.5 font-mono text-[10px] font-bold uppercase">
                YOU
              </span>
            </div>

            {/* Top-right Live Rep Counter */}
            <div className="absolute right-4 top-4 flex flex-col items-end rounded-2xl border border-white/15 bg-black/70 px-4 py-2 backdrop-blur-md">
              <span className="font-mono text-[10px] uppercase tracking-widest text-[var(--on-espresso)]/70">
                Reps
              </span>
              <span className="font-mono text-4xl font-black tabular-nums text-[var(--primary)]">
                {repCount}
              </span>
            </div>

            {/* Bottom-left AI Pose Status */}
            <div className="absolute bottom-4 left-4 flex flex-wrap items-center gap-2">
              <div className="flex items-center gap-1.5 rounded-full border border-white/15 bg-black/65 px-3 py-1 text-xs backdrop-blur-md">
                <Sparkles className="h-3.5 w-3.5 text-[var(--primary)]" />
                <span className="font-mono font-semibold">{poseState}</span>
              </div>
              <div className="rounded-full border border-white/15 bg-black/65 px-3 py-1 font-mono text-xs backdrop-blur-md">
                AI {confidencePct}%
              </div>
              {!framingOk && cameraReady && (
                <div className="flex items-center gap-1 rounded-full bg-[var(--ochre)]/90 px-3 py-1 text-xs font-semibold text-white">
                  <ShieldAlert className="h-3.5 w-3.5" />
                  Adjust Framing
                </div>
              )}
            </div>
          </div>
        </section>

        {/* RIGHT / BOTTOM: Opponent WebRTC Video */}
        <section className="relative flex min-h-[300px] flex-col overflow-hidden rounded-3xl border border-[var(--espresso-border)] bg-[var(--espresso-surface)] shadow-2xl">
          <div className="relative flex-1 bg-black">
            <video
              ref={remoteVideoRef}
              autoPlay
              playsInline
              className="h-full w-full object-cover"
            />

            {rtcState !== "connected" && (
              <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center bg-black/50 p-6 text-center">
                <Radio className="mb-2 h-8 w-8 animate-pulse text-[var(--ochre)]" />
                <p className="font-mono text-xs uppercase tracking-widest text-[var(--on-espresso)]/80">
                  {participants.opponent
                    ? `Video Stream: ${rtcState}`
                    : "Waiting for Opponent..."}
                </p>
              </div>
            )}

            {/* Top-left Opponent Info */}
            <div className="absolute left-4 top-4 flex items-center gap-2.5 rounded-full border border-white/15 bg-black/60 px-3.5 py-1.5 backdrop-blur-md">
              <span className="text-base">
                {getCountryFlag(participants.opponent?.country)}
              </span>
              <span className="text-sm font-bold">
                {participants.opponent?.username || "Opponent"}
              </span>
              <span
                className={`h-2 w-2 rounded-full ${
                  participants.opponent?.connected
                    ? "bg-[var(--success)]"
                    : "bg-[var(--error)]"
                }`}
              />
            </div>

            {/* Top-right Opponent Rep Counter */}
            <div className="absolute right-4 top-4 flex flex-col items-end rounded-2xl border border-white/15 bg-black/70 px-4 py-2 backdrop-blur-md">
              <span className="font-mono text-[10px] uppercase tracking-widest text-[var(--on-espresso)]/70">
                Reps
              </span>
              <span className="font-mono text-4xl font-black tabular-nums text-[var(--on-espresso)]">
                {participants.opponent?.reps ?? 0}
              </span>
            </div>

            {/* Bottom-left Opponent Connection Status */}
            <div className="absolute bottom-4 left-4 flex items-center gap-2">
              <div className="flex items-center gap-1.5 rounded-full border border-white/15 bg-black/65 px-3 py-1 font-mono text-xs backdrop-blur-md">
                {participants.opponent?.connected ? (
                  <>
                    <Wifi className="h-3.5 w-3.5 text-[var(--success)]" />
                    <span>Connected</span>
                  </>
                ) : (
                  <>
                    <WifiOff className="h-3.5 w-3.5 text-[var(--error)]" />
                    <span>Disconnected</span>
                  </>
                )}
              </div>
            </div>
          </div>
        </section>
      </main>

      {/* Bottom Control & Telemetry Bar */}
      <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--espresso-border)] bg-[var(--espresso-surface)] px-4 py-3 sm:px-6">
        <div className="flex flex-wrap items-center gap-4 text-xs text-[var(--on-espresso)]/75">
          <div className="flex items-center gap-1.5">
            <Wifi className="h-4 w-4 text-[var(--primary)]" />
            <span className="font-mono">P2P: {rtcState}</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Camera className="h-4 w-4 text-[var(--primary)]" />
            <span className="font-mono">
              Cam: {cameraReady ? "Ready" : cameraError ? "Error" : "Loading"}
            </span>
          </div>
          <div className="flex items-center gap-1.5">
            <Sparkles className="h-4 w-4 text-[var(--primary)]" />
            <span className="font-mono">AI: {confidencePct}%</span>
          </div>
        </div>

        {room?.status === "waiting" && (
          <button
            type="button"
            disabled={readyLoading}
            onClick={handleReady}
            className={`inline-flex items-center gap-2 rounded-full px-6 py-2 text-xs font-bold uppercase tracking-widest transition ${
              participants.me?.ready
                ? "bg-[var(--success)] text-[var(--on-success)]"
                : "bg-[var(--primary)] text-[var(--on-primary)] hover:bg-[var(--primary-pressed)]"
            }`}
          >
            <Check className="h-4 w-4" />
            {participants.me?.ready ? "Ready! Waiting..." : "Ready to Duel"}
          </button>
        )}
      </footer>
    </div>
  );
}

export default function DuelArenaPage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-screen items-center justify-center bg-[var(--espresso)] text-[var(--on-espresso)]">
          <Loader2 className="h-8 w-8 animate-spin text-[var(--primary)]" />
        </div>
      }
    >
      <DuelArenaContent />
    </Suspense>
  );
}
