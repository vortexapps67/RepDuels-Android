"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { onAuthStateChanged, type User } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { motion, AnimatePresence } from "framer-motion";
import {
  Swords,
  Shield,
  Zap,
  Flame,
  X,
  CheckCircle2,
  Loader2,
  AlertCircle,
  ArrowLeft,
} from "lucide-react";
import { auth, firestore } from "@/lib/firebase";
import {
  joinMatchmakingQueue,
  listenForMatchFound,
  cancelMatchmakingQueue,
  type MatchFoundPayload,
} from "@/lib/multiplayer/matchmaking";
import type { ExerciseType, MatchMode, UserProfile } from "@/lib/types";
import { NavDock } from "@/components/NavDock";

type SearchStatus = "idle" | "searching" | "found" | "error";

const MODES: { id: MatchMode; label: string; desc: string; duration: string; icon: typeof Swords }[] = [
  {
    id: "ranked",
    label: "Ranked Duel",
    desc: "60s ELO-rated 1v1",
    duration: "60s",
    icon: Shield,
  },
  {
    id: "casual",
    label: "Casual",
    desc: "60s unrated match",
    duration: "60s",
    icon: Flame,
  },
  {
    id: "blitz",
    label: "Blitz",
    desc: "30s sprint duel",
    duration: "30s",
    icon: Zap,
  },
];

export default function MatchmakingPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [authLoading, setAuthLoading] = useState(true);

  const [selectedMode, setSelectedMode] = useState<MatchMode>("ranked");
  const [selectedExercise] = useState<ExerciseType>("pushups");
  const [status, setStatus] = useState<SearchStatus>("idle");
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [matchPayload, setMatchPayload] = useState<MatchFoundPayload | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const unsubMatchRef = useRef<(() => void) | null>(null);
  const timerRef = useRef<ReturnType<typeof setInterval> | null>(null);
  const redirectTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (firebaseUser) => {
      setUser(firebaseUser);
      if (firebaseUser) {
        try {
          const snap = await getDoc(doc(firestore, "users", firebaseUser.uid));
          if (snap.exists()) {
            setProfile(snap.data() as UserProfile);
          }
        } catch {
          // Fallback to basic auth info if Firestore profile is unavailable
        }
      }
      setAuthLoading(false);
    });
    return () => unsub();
  }, []);

  useEffect(() => {
    return () => {
      if (unsubMatchRef.current) unsubMatchRef.current();
      if (timerRef.current) clearInterval(timerRef.current);
      if (redirectTimeoutRef.current) clearTimeout(redirectTimeoutRef.current);
    };
  }, []);

  const handleMatchFound = (payload: MatchFoundPayload) => {
    if (timerRef.current) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (unsubMatchRef.current) {
      unsubMatchRef.current();
      unsubMatchRef.current = null;
    }
    setMatchPayload(payload);
    setStatus("found");

    redirectTimeoutRef.current = setTimeout(() => {
      router.push(`/duel/${payload.roomId}`);
    }, 1500);
  };

  const handleFindOpponent = async () => {
    if (!user) {
      router.push("/auth");
      return;
    }

    setErrorMsg(null);
    setElapsedSeconds(0);
    setStatus("searching");

    if (timerRef.current) clearInterval(timerRef.current);
    timerRef.current = setInterval(() => {
      setElapsedSeconds((prev) => prev + 1);
    }, 1000);

    // Listen for match-found notifications in RTDB
    if (unsubMatchRef.current) unsubMatchRef.current();
    unsubMatchRef.current = listenForMatchFound(user.uid, (payload) => {
      handleMatchFound(payload);
    });

    try {
      const displayName =
        profile?.displayName ||
        user.displayName ||
        user.email?.split("@")[0] ||
        "Athlete";
      const elo = profile?.elo ?? 1000;

      const result = await joinMatchmakingQueue({
        uid: user.uid,
        displayName,
        elo,
        exercise: selectedExercise,
        mode: selectedMode,
      });

      if (result.matched && result.roomId) {
        // listenForMatchFound will also fire, but handle immediately if needed
        setStatus((prev) => {
          if (prev !== "found") {
            redirectTimeoutRef.current = setTimeout(() => {
              router.push(`/duel/${result.roomId}`);
            }, 1500);
            return "found";
          }
          return prev;
        });
      }
    } catch (err) {
      if (timerRef.current) {
        clearInterval(timerRef.current);
        timerRef.current = null;
      }
      if (unsubMatchRef.current) {
        unsubMatchRef.current();
        unsubMatchRef.current = null;
      }
      setStatus("error");
      setErrorMsg(
        err instanceof Error ? err.message : "Failed to join matchmaking queue."
      );
    }
  };

  const handleCancel = async () => {
    if (timerRef.current) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (unsubMatchRef.current) {
      unsubMatchRef.current();
      unsubMatchRef.current = null;
    }
    if (user) {
      try {
        await cancelMatchmakingQueue(user.uid);
      } catch {
        // Ignore cleanup errors on cancel
      }
    }
    setStatus("idle");
    setElapsedSeconds(0);
  };

  const formatElapsed = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${s.toString().padStart(2, "0")}`;
  };

  if (authLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[var(--background)]">
        <Loader2 className="h-8 w-8 animate-spin text-[var(--primary)]" />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[var(--background)] px-4 pb-28 pt-8 text-[var(--foreground)] sm:px-6 lg:px-8">
      <div className="mx-auto max-w-2xl">
        {/* Header */}
        <div className="mb-8 flex items-center justify-between">
          <Link
            href="/dashboard"
            className="inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] px-4 py-2 text-xs font-semibold tracking-wide transition hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:hover:bg-[var(--espresso-surface)]"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Dashboard
          </Link>
          <div className="text-right">
            <p className="font-mono text-xs uppercase tracking-widest text-[var(--stone-muted)]">
              Live Queue
            </p>
            <p className="font-serif text-lg font-semibold">
              {profile?.displayName || user?.displayName || "Guest Athlete"}
            </p>
          </div>
        </div>

        {/* Main Card */}
        <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)]/60 p-6 shadow-xl backdrop-blur-md dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/80 sm:p-10">
          <div className="mb-8 text-center">
            <span className="inline-block rounded-full bg-[var(--primary)]/10 px-3 py-1 font-mono text-[11px] font-bold uppercase tracking-widest text-[var(--primary)]">
              1v1 Push-Up Arena
            </span>
            <h1 className="mt-3 font-serif text-4xl font-bold tracking-tight sm:text-5xl">
              Find Your Opponent
            </h1>
            <p className="mt-2 text-sm text-[var(--stone-muted)]">
              Real-time Firebase matchmaking. You will be paired with a live
              athlete.
            </p>
          </div>

          <AnimatePresence mode="wait">
            {status === "idle" || status === "error" ? (
              <motion.div
                key="setup"
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -8 }}
                className="space-y-6"
              >
                {/* Mode Selection */}
                <div>
                  <label className="mb-3 block font-mono text-xs uppercase tracking-widest text-[var(--stone-muted)]">
                    Select Match Mode
                  </label>
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                    {MODES.map((m) => {
                      const Icon = m.icon;
                      const active = selectedMode === m.id;
                      return (
                        <button
                          key={m.id}
                          type="button"
                          onClick={() => setSelectedMode(m.id)}
                          className={`flex flex-col items-start rounded-2xl border p-4 text-left transition-all ${
                            active
                              ? "border-[var(--primary)] bg-[var(--primary)]/10 shadow-sm"
                              : "border-[var(--stone-border)] bg-[var(--background)]/50 hover:border-[var(--primary)]/50 dark:border-[var(--espresso-border)]"
                          }`}
                        >
                          <div className="mb-2 flex w-full items-center justify-between">
                            <Icon
                              className={`h-5 w-5 ${
                                active
                                  ? "text-[var(--primary)]"
                                  : "text-[var(--stone-muted)]"
                              }`}
                            />
                            <span className="font-mono text-xs font-bold text-[var(--stone-muted)]">
                              {m.duration}
                            </span>
                          </div>
                          <span className="font-serif text-lg font-bold">
                            {m.label}
                          </span>
                          <span className="mt-0.5 text-xs text-[var(--stone-muted)]">
                            {m.desc}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                {errorMsg && (
                  <div className="flex items-center gap-2 rounded-xl border border-[var(--error)]/40 bg-[var(--error)]/10 px-4 py-3 text-sm text-[var(--error)]">
                    <AlertCircle className="h-4 w-4 shrink-0" />
                    <span>{errorMsg}</span>
                  </div>
                )}

                {!user ? (
                  <Link
                    href="/auth"
                    className="flex w-full items-center justify-center gap-2 rounded-full bg-[var(--primary)] px-6 py-4 text-sm font-bold uppercase tracking-widest text-[var(--on-primary)] shadow-lg transition hover:bg-[var(--primary-pressed)]"
                  >
                    Sign In to Enter Queue
                  </Link>
                ) : (
                  <button
                    type="button"
                    onClick={handleFindOpponent}
                    className="flex w-full items-center justify-center gap-3 rounded-full bg-[var(--primary)] px-6 py-4 text-sm font-bold uppercase tracking-widest text-[var(--on-primary)] shadow-lg transition hover:bg-[var(--primary-pressed)] active:scale-[0.99]"
                  >
                    <Swords className="h-5 w-5" />
                    Find Opponent
                  </button>
                )}
              </motion.div>
            ) : status === "searching" ? (
              <motion.div
                key="searching"
                initial={{ opacity: 0, scale: 0.96 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.96 }}
                className="flex flex-col items-center py-6 text-center"
              >
                <div className="relative mb-6 flex h-32 w-32 items-center justify-center">
                  <motion.span
                    animate={{ scale: [1, 1.5], opacity: [0.6, 0] }}
                    transition={{
                      repeat: Infinity,
                      duration: 1.8,
                      ease: "easeOut",
                    }}
                    className="absolute inset-0 rounded-full border-2 border-[var(--primary)]"
                  />
                  <motion.span
                    animate={{ scale: [1, 1.3], opacity: [0.5, 0] }}
                    transition={{
                      repeat: Infinity,
                      duration: 1.8,
                      delay: 0.6,
                      ease: "easeOut",
                    }}
                    className="absolute inset-0 rounded-full border-2 border-[var(--primary)]"
                  />
                  <div className="flex h-20 w-20 items-center justify-center rounded-full bg-[var(--primary)] text-[var(--on-primary)] shadow-lg">
                    <Swords className="h-8 w-8 animate-pulse" />
                  </div>
                </div>

                <h2 className="font-serif text-2xl font-bold">
                  Searching for Opponent...
                </h2>
                <p className="mt-1 font-mono text-xs uppercase tracking-widest text-[var(--stone-muted)]">
                  {selectedMode} · Push-Ups · Queue Time{" "}
                  <span className="tabular-nums font-bold text-[var(--foreground)]">
                    {formatElapsed(elapsedSeconds)}
                  </span>
                </p>

                <button
                  type="button"
                  onClick={handleCancel}
                  className="mt-8 inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] px-6 py-2.5 text-xs font-bold uppercase tracking-widest transition hover:bg-[var(--error)]/10 hover:text-[var(--error)] dark:border-[var(--espresso-border)]"
                >
                  <X className="h-4 w-4" />
                  Cancel Search
                </button>
              </motion.div>
            ) : (
              <motion.div
                key="found"
                initial={{ opacity: 0, scale: 0.95 }}
                animate={{ opacity: 1, scale: 1 }}
                className="flex flex-col items-center py-8 text-center"
              >
                <div className="mb-4 flex h-20 w-20 items-center justify-center rounded-full bg-[var(--success)] text-[var(--on-success)] shadow-lg">
                  <CheckCircle2 className="h-10 w-10" />
                </div>
                <h2 className="font-serif text-3xl font-bold">
                  Opponent Found!
                </h2>
                {matchPayload?.opponentName && (
                  <p className="mt-2 text-base font-semibold text-[var(--primary)]">
                    vs {matchPayload.opponentName}
                  </p>
                )}
                <p className="mt-2 font-mono text-xs uppercase tracking-widest text-[var(--stone-muted)]">
                  Entering Duel Arena...
                </p>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </div>

      <NavDock />
    </div>
  );
}
