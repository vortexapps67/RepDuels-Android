"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import {
  Activity,
  Camera,
  CameraOff,
  CheckCircle2,
  Loader2,
  RotateCcw,
  Save,
  Sparkles,
  Swords,
  Volume2,
  VolumeX,
} from "lucide-react";
import { useAuth } from "@/components/AuthProvider";
import { usePushupDetector } from "@/hooks/usePushupDetector";
import { saveWorkoutSession } from "@/lib/db";

interface AiAnalysis {
  exerciseRecognized: string;
  formVerdict: string;
  coachingTips: string[];
  model?: string;
}

export default function ArenaLabPage() {
  const { user } = useAuth();
  const {
    videoRef,
    canvasRef,
    repCount,
    state,
    elbowAngle,
    bodyAlignmentAngle,
    formScore,
    feedback,
    confidence,
    framingOk,
    error,
    isReady,
    start,
    stop,
    reset,
    captureSnapshot,
  } = usePushupDetector();

  const [cameraActive, setCameraActive] = useState(false);
  const [starting, setStarting] = useState(false);
  const [soundOn, setSoundOn] = useState(true);
  const [elapsedSec, setElapsedSec] = useState(0);

  const [aiLoading, setAiLoading] = useState(false);
  const [aiResult, setAiResult] = useState<AiAnalysis | null>(null);
  const [aiError, setAiError] = useState<string | null>(null);

  const [saving, setSaving] = useState(false);
  const [saveMessage, setSaveMessage] = useState<string | null>(null);

  const prevRepsRef = useRef(0);

  // Elapsed timer while camera is active
  useEffect(() => {
    if (!cameraActive || !isReady) return;
    const id = setInterval(() => setElapsedSec((s) => s + 1), 1000);
    return () => clearInterval(id);
  }, [cameraActive, isReady]);

  // Audio beep on each verified rep
  useEffect(() => {
    if (repCount > prevRepsRef.current && soundOn) {
      try {
        const ctx = new AudioContext();
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = "sine";
        osc.frequency.value = 660;
        gain.gain.value = 0.08;
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + 0.09);
      } catch {
        // AudioContext may be blocked
      }
    }
    prevRepsRef.current = repCount;
  }, [repCount, soundOn]);

  const handleToggleCamera = async () => {
    if (cameraActive) {
      stop();
      setCameraActive(false);
      return;
    }
    setStarting(true);
    setSaveMessage(null);
    setAiError(null);
    await start();
    setCameraActive(true);
    setStarting(false);
  };

  const handleReset = () => {
    reset();
    setElapsedSec(0);
    setSaveMessage(null);
    setAiResult(null);
    prevRepsRef.current = 0;
  };

  const handleAiFormCheck = async () => {
    setAiLoading(true);
    setAiError(null);
    try {
      const snapshot = cameraActive ? captureSnapshot() : null;
      const res = await fetch("/api/coach", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          exercise: "Push-Up",
          reps: repCount,
          opponentReps: 0,
          formScore,
          durationSec: Math.max(1, elapsedSec),
          outcome: "win",
          imageBase64: snapshot ?? undefined,
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        throw new Error(data?.error || "AI Coach request failed.");
      }
      setAiResult(data as AiAnalysis);
    } catch (err) {
      setAiError(
        err instanceof Error ? err.message : "Could not run AI form check."
      );
    } finally {
      setAiLoading(false);
    }
  };

  const handleSaveSession = async () => {
    if (!user) {
      setSaveMessage("Sign in first to save your reps to the database.");
      return;
    }
    if (repCount <= 0) {
      setSaveMessage("Complete at least 1 verified rep before saving.");
      return;
    }
    setSaving(true);
    setSaveMessage(null);
    try {
      await saveWorkoutSession({
        uid: user.uid,
        exercise: "pushups",
        reps: repCount,
        avgFormScore: formScore,
        durationSeconds: Math.max(1, elapsedSec),
        aiVerdict: aiResult?.formVerdict,
      });
      setSaveMessage(`Saved ${repCount} verified pushups to your profile.`);
    } catch (err) {
      setSaveMessage(
        err instanceof Error ? err.message : "Failed to save workout."
      );
    } finally {
      setSaving(false);
    }
  };

  const depthPercent = Math.max(
    0,
    Math.min(100, Math.round(((165 - elbowAngle) / (165 - 88)) * 100))
  );

  return (
    <div className="mx-auto max-w-6xl px-5 py-8">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-semibold tracking-[-0.02em] sm:text-4xl">
            AI Pushup &amp; Form Lab
          </h1>
          <p className="mt-1.5 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
            Live MediaPipe pose tracking, rep counting, and Nemotron Vision form
            analysis.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={() => setSoundOn((v) => !v)}
            className="inline-flex items-center gap-2 rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-4 py-2 text-sm font-medium dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
          >
            {soundOn ? (
              <Volume2 className="h-4 w-4 text-[var(--primary)]" strokeWidth={1.6} />
            ) : (
              <VolumeX className="h-4 w-4" strokeWidth={1.6} />
            )}
            {soundOn ? "Audio on" : "Muted"}
          </button>

          <Link
            href="/matchmaking"
            className="inline-flex items-center gap-2 rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-4 py-2 text-sm font-medium hover:border-[var(--on-alabaster)]/30 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
          >
            <Swords className="h-4 w-4 text-[var(--primary)]" strokeWidth={1.6} />
            1v1 Duel mode
          </Link>
        </div>
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-12">
        {/* Camera + Pose Overlay */}
        <div className="lg:col-span-8">
          <div className="relative aspect-video overflow-hidden rounded-2xl border border-[var(--stone-border)] bg-[#0e0e0d] dark:border-[var(--espresso-border)]">
            <video
              ref={videoRef}
              playsInline
              muted
              className="h-full w-full -scale-x-100 object-cover"
            />
            <canvas
              ref={canvasRef}
              className="pointer-events-none absolute inset-0 h-full w-full -scale-x-100 object-cover"
            />

            {!cameraActive && (
              <div className="absolute inset-0 flex flex-col items-center justify-center gap-4 bg-[#111110]/90 p-6 text-center text-[#f4f1ea]">
                <span className="flex h-14 w-14 items-center justify-center rounded-2xl bg-[var(--primary)] text-[var(--on-primary)]">
                  <Camera className="h-7 w-7" />
                </span>
                <div>
                  <h2 className="font-display text-2xl font-bold uppercase">
                    Camera Ready for Pose Detection
                  </h2>
                  <p className="mt-1 max-w-md text-xs text-[#f4f1ea]/70">
                    Place your device on the floor or a low angle so your
                    shoulders, elbows, hips, and ankles are visible.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={handleToggleCamera}
                  disabled={starting}
                  className="inline-flex items-center gap-2 rounded-xl bg-[var(--primary)] px-6 py-3 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] hover:bg-[var(--primary-pressed)] disabled:opacity-60"
                >
                  {starting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      Loading Pose Model...
                    </>
                  ) : (
                    <>
                      <Camera className="h-4 w-4" />
                      Start Camera &amp; AI Judge
                    </>
                  )}
                </button>
              </div>
            )}

            {/* Top HUD */}
            {cameraActive && (
              <div className="pointer-events-none absolute inset-x-4 top-4 flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 rounded-xl bg-black/70 px-3 py-1.5 text-xs font-bold text-white backdrop-blur-md">
                  <span
                    className={`h-2 w-2 rounded-full ${
                      framingOk ? "bg-[#22c55e]" : "bg-[#f59e0b]"
                    }`}
                  />
                  <span>{framingOk ? "Full Body Framed" : "Adjust Framing"}</span>
                  <span className="font-mono text-white/65">
                    {Math.round(confidence * 100)}% conf
                  </span>
                </div>

                <div className="rounded-xl bg-black/70 px-3 py-1.5 font-mono text-xs font-bold text-white backdrop-blur-md">
                  {state}
                </div>
              </div>
            )}

            {/* Bottom Live Feedback Banner */}
            {cameraActive && (
              <div className="pointer-events-none absolute inset-x-4 bottom-4 flex items-center justify-between gap-3 rounded-xl bg-black/75 px-4 py-2.5 text-xs font-semibold text-white backdrop-blur-md">
                <span>{feedback}</span>
                <span className="font-mono tabular-nums text-white/80">
                  {Math.floor(elapsedSec / 60)}:
                  {String(elapsedSec % 60).padStart(2, "0")}
                </span>
              </div>
            )}
          </div>

          {error && (
            <div className="mt-3 rounded-xl border border-[var(--error)]/40 bg-[var(--error)]/10 px-4 py-3 text-xs font-semibold text-[var(--error)]">
              {error.message}
            </div>
          )}

          {/* Controls */}
          <div className="mt-4 flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={handleToggleCamera}
              disabled={starting}
              className={`inline-flex items-center gap-2 rounded-xl px-5 py-2.5 text-sm font-medium transition-colors ${
                cameraActive
                  ? "border border-[var(--stone-border)] bg-[var(--travertine)] text-[var(--on-alabaster)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)] dark:text-[var(--on-espresso)]"
                  : "bg-[var(--primary)] text-[var(--on-primary)] hover:bg-[var(--primary-pressed)]"
              }`}
            >
              {cameraActive ? (
                <>
                  <CameraOff className="h-4 w-4" strokeWidth={1.6} /> Stop camera
                </>
              ) : (
                <>
                  <Camera className="h-4 w-4" strokeWidth={1.6} /> Start camera
                </>
              )}
            </button>

            <button
              type="button"
              onClick={handleReset}
              className="inline-flex items-center gap-2 rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-4 py-2.5 text-sm font-medium hover:border-[var(--on-alabaster)]/30 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
            >
              <RotateCcw className="h-4 w-4" strokeWidth={1.6} />
              Reset set
            </button>

            <button
              type="button"
              onClick={handleAiFormCheck}
              disabled={aiLoading}
              className="inline-flex items-center gap-2 rounded-xl border border-[var(--primary)]/35 bg-[var(--primary)]/10 px-4 py-2.5 text-sm font-medium text-[var(--primary)] hover:bg-[var(--primary)]/15 disabled:opacity-60"
            >
              {aiLoading ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Sparkles className="h-4 w-4" strokeWidth={1.6} />
              )}
              AI form check
            </button>

            <button
              type="button"
              onClick={handleSaveSession}
              disabled={saving || repCount === 0}
              className="ml-auto inline-flex items-center gap-2 rounded-xl bg-[var(--success)] px-4 py-2.5 text-sm font-medium text-[var(--on-success)] disabled:opacity-50"
            >
              {saving ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Save className="h-4 w-4" strokeWidth={1.6} />
              )}
              Save set
            </button>
          </div>

          {saveMessage && (
            <p className="mt-2.5 flex items-center gap-1.5 text-xs font-semibold text-[var(--success)]">
              <CheckCircle2 className="h-4 w-4" />
              {saveMessage}
            </p>
          )}
        </div>

        {/* Right Telemetry + AI Coach Verdict */}
        <div className="space-y-4 lg:col-span-4">
          <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/65">
                Verified Pushups
              </span>
              <Activity className="h-4 w-4 text-[var(--primary)]" />
            </div>
            <p className="mt-2 font-mono text-6xl font-extrabold tabular-nums">
              {repCount}
            </p>

            <div className="mt-5 space-y-3">
              <div>
                <div className="flex justify-between text-xs font-semibold">
                  <span>Rep Depth</span>
                  <span className="font-mono tabular-nums">{depthPercent}%</span>
                </div>
                <div className="mt-1 h-2 overflow-hidden rounded-full bg-[var(--stone-surface)] dark:bg-[var(--espresso-elevated)]">
                  <div
                    className="h-full rounded-full bg-[var(--primary)] transition-all duration-150"
                    style={{ width: `${depthPercent}%` }}
                  />
                </div>
              </div>

              <div className="grid grid-cols-3 gap-2 pt-2">
                <div className="rounded-xl bg-[var(--alabaster)] p-2.5 dark:bg-[var(--espresso)]">
                  <p className="text-[10px] font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Elbow
                  </p>
                  <p className="mt-0.5 font-mono text-lg font-bold tabular-nums">
                    {elbowAngle}°
                  </p>
                </div>
                <div className="rounded-xl bg-[var(--alabaster)] p-2.5 dark:bg-[var(--espresso)]">
                  <p className="text-[10px] font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Plank
                  </p>
                  <p className="mt-0.5 font-mono text-lg font-bold tabular-nums">
                    {bodyAlignmentAngle}°
                  </p>
                </div>
                <div className="rounded-xl bg-[var(--alabaster)] p-2.5 dark:bg-[var(--espresso)]">
                  <p className="text-[10px] font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Form
                  </p>
                  <p className="mt-0.5 font-mono text-lg font-bold tabular-nums text-[var(--success)]">
                    {formScore}%
                  </p>
                </div>
              </div>
            </div>
          </div>

          {/* AI Vision Form Check Card */}
          <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[var(--primary)]" />
              <h2 className="font-display text-xl font-bold uppercase">
                AI Form Analysis
              </h2>
            </div>

            {aiError && (
              <p className="mt-3 rounded-lg bg-[var(--error)]/10 p-2.5 text-xs font-medium text-[var(--error)]">
                {aiError}
              </p>
            )}

            {aiResult ? (
              <div className="mt-3 space-y-2.5 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Detected Exercise
                  </span>
                  <span className="font-bold text-[var(--primary)]">
                    {aiResult.exerciseRecognized}
                  </span>
                </div>
                <p className="rounded-xl bg-[var(--alabaster)] p-3 font-semibold dark:bg-[var(--espresso)]">
                  {aiResult.formVerdict}
                </p>
                <ul className="space-y-1.5 text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/75">
                  {aiResult.coachingTips.map((tip, i) => (
                    <li key={i} className="flex items-start gap-1.5">
                      <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--success)]" />
                      <span>{tip}</span>
                    </li>
                  ))}
                </ul>
              </div>
            ) : (
              <p className="mt-2 text-xs leading-relaxed text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                Click <strong>AI Vision Form Check</strong> at any time to
                analyze your current camera posture and rep telemetry with
                NVIDIA Llama Vision.
              </p>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
