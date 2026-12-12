"use client";

import { Suspense, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import Link from "next/link";
import { onAuthStateChanged, type User } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { get, ref } from "firebase/database";
import { motion } from "framer-motion";
import {
  Trophy,
  Swords,
  LayoutDashboard,
  Clock,
  Activity,
  Award,
  Loader2,
  Scale,
} from "lucide-react";
import { auth, database, firestore } from "@/lib/firebase";
import type { MatchResult } from "@/lib/types";
import type { DuelRoomState } from "@/lib/multiplayer/duelRoom";
import { NavDock } from "@/components/NavDock";

function ResultsContent() {
  const params = useParams<{ roomId: string }>();
  const roomId = params?.roomId;

  const [user, setUser] = useState<User | null>(null);
  const [result, setResult] = useState<MatchResult | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, (u) => {
      setUser(u);
    });
    return () => unsub();
  }, []);

  useEffect(() => {
    if (!roomId) return;
    let active = true;

    async function loadResults() {
      try {
        const matchSnap = await getDoc(doc(firestore, "matches", roomId!));
        if (matchSnap.exists() && active) {
          setResult(matchSnap.data() as MatchResult);
          setLoading(false);
          return;
        }

        // Fallback to RTDB if Firestore record is not yet present
        const rtdbSnap = await get(ref(database, `duels/${roomId}`));
        if (rtdbSnap.exists() && active) {
          const room = rtdbSnap.val() as DuelRoomState;
          const participants = Object.values(room.participants || {});
          if (participants.length >= 2) {
            const [p1, p2] = participants;
            let winnerUid: string | "draw" = "draw";
            if (p1.reps > p2.reps) winnerUid = p1.uid;
            else if (p2.reps > p1.reps) winnerUid = p2.uid;

            setResult({
              matchId: roomId!,
              exercise: room.exercise,
              mode: room.mode,
              winnerUid,
              durationSeconds: room.duration || 60,
              completedAt: Date.now(),
              players: participants.map((p) => ({
                uid: p.uid,
                displayName: p.username,
                reps: p.reps,
                formScore: p.formScore ?? 100,
                eloBefore: p.elo ?? 1000,
                eloAfter: p.elo ?? 1000,
                eloDelta: 0,
              })),
            });
          }
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadResults();
    return () => {
      active = false;
    };
  }, [roomId]);

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[var(--background)]">
        <Loader2 className="h-8 w-8 animate-spin text-[var(--primary)]" />
      </div>
    );
  }

  if (!result || result.players.length < 2) {
    return (
      <div className="flex min-h-screen flex-col items-center justify-center bg-[var(--background)] px-4 text-center text-[var(--foreground)]">
        <h1 className="font-serif text-3xl font-bold">Match Not Found</h1>
        <p className="mt-2 text-sm text-[var(--stone-muted)]">
          We couldn&apos;t locate the results for this duel.
        </p>
        <Link
          href="/dashboard"
          className="mt-6 rounded-full bg-[var(--primary)] px-6 py-3 text-xs font-bold uppercase tracking-widest text-[var(--on-primary)]"
        >
          Return to Dashboard
        </Link>
      </div>
    );
  }

  const [p1, p2] = result.players;
  const repDiff = Math.abs(p1.reps - p2.reps);
  const isDraw = result.winnerUid === "draw";
  const isWinner = user?.uid ? result.winnerUid === user.uid : false;
  const winnerPlayer = result.players.find((p) => p.uid === result.winnerUid);

  const headline = isDraw
    ? "Draw Match"
    : user
      ? isWinner
        ? "Victory"
        : "Defeat"
      : `${winnerPlayer?.displayName ?? "Winner"} Wins`;

  return (
    <div className="min-h-screen bg-[var(--background)] px-4 pb-28 pt-10 text-[var(--foreground)] sm:px-6 lg:px-8">
      <motion.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        className="mx-auto max-w-3xl space-y-6"
      >
        {/* Winner Announcement Banner */}
        <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)]/70 p-8 text-center shadow-xl backdrop-blur-md dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/80">
          <div
            className={`mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-full shadow-lg ${
              isDraw
                ? "bg-[var(--ochre)] text-white"
                : isWinner || !user
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "bg-[var(--stone-muted)] text-white"
            }`}
          >
            {isDraw ? (
              <Scale className="h-8 w-8" />
            ) : (
              <Trophy className="h-8 w-8" />
            )}
          </div>
          <p className="font-mono text-xs uppercase tracking-widest text-[var(--stone-muted)]">
            {result.mode} · {result.exercise}
          </p>
          <h1 className="mt-2 font-serif text-5xl font-bold tracking-tight">
            {headline}
          </h1>
          <p className="mt-2 text-sm text-[var(--stone-muted)]">
            {isDraw
              ? `Both athletes finished tied at ${p1.reps} reps.`
              : `${winnerPlayer?.displayName ?? "Winner"} won by ${repDiff} ${
                  repDiff === 1 ? "rep" : "reps"
                }.`}
          </p>
        </div>

        {/* Both Participants' Scores */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          {result.players.map((player) => {
            const won = result.winnerUid === player.uid;
            const isMe = user?.uid === player.uid;
            return (
              <div
                key={player.uid}
                className={`rounded-3xl border p-6 shadow-md transition ${
                  won
                    ? "border-[var(--primary)] bg-[var(--primary)]/10"
                    : "border-[var(--stone-border)] bg-[var(--travertine)]/50 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/60"
                }`}
              >
                <div className="flex items-center justify-between">
                  <div>
                    <span className="font-serif text-xl font-bold">
                      {player.displayName}
                    </span>
                    {isMe && (
                      <span className="ml-2 rounded-full bg-[var(--primary)] px-2 py-0.5 font-mono text-[10px] font-bold uppercase text-[var(--on-primary)]">
                        YOU
                      </span>
                    )}
                  </div>
                  {won && (
                    <span className="rounded-full bg-[var(--primary)]/20 px-3 py-1 font-mono text-[10px] font-bold uppercase tracking-widest text-[var(--primary)]">
                      Winner
                    </span>
                  )}
                </div>

                <div className="mt-5 flex items-baseline justify-between">
                  <div>
                    <p className="font-mono text-[10px] uppercase tracking-widest text-[var(--stone-muted)]">
                      Verified Reps
                    </p>
                    <p className="font-mono text-5xl font-black tabular-nums">
                      {player.reps}
                    </p>
                  </div>
                  <div className="text-right">
                    <p className="font-mono text-[10px] uppercase tracking-widest text-[var(--stone-muted)]">
                      Form Score
                    </p>
                    <p className="font-mono text-lg font-bold tabular-nums">
                      {player.formScore}%
                    </p>
                    {result.mode === "ranked" && (
                      <p
                        className={`font-mono text-xs font-bold ${
                          player.eloDelta >= 0
                            ? "text-[var(--success)]"
                            : "text-[var(--error)]"
                        }`}
                      >
                        {player.eloDelta >= 0 ? "+" : ""}
                        {player.eloDelta} ELO
                      </p>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        {/* Match Statistics */}
        <div className="grid grid-cols-3 gap-3 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)]/50 p-5 text-center dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/60">
          <div>
            <Clock className="mx-auto mb-1 h-4 w-4 text-[var(--primary)]" />
            <p className="font-mono text-[10px] uppercase tracking-widest text-[var(--stone-muted)]">
              Duration
            </p>
            <p className="font-mono text-lg font-bold tabular-nums">
              {result.durationSeconds}s
            </p>
          </div>
          <div>
            <Activity className="mx-auto mb-1 h-4 w-4 text-[var(--primary)]" />
            <p className="font-mono text-[10px] uppercase tracking-widest text-[var(--stone-muted)]">
              Rep Diff
            </p>
            <p className="font-mono text-lg font-bold tabular-nums">
              {repDiff}
            </p>
          </div>
          <div>
            <Award className="mx-auto mb-1 h-4 w-4 text-[var(--primary)]" />
            <p className="font-mono text-[10px] uppercase tracking-widest text-[var(--stone-muted)]">
              Total Reps
            </p>
            <p className="font-mono text-lg font-bold tabular-nums">
              {p1.reps + p2.reps}
            </p>
          </div>
        </div>

        {/* Actions */}
        <div className="flex flex-col gap-3 sm:flex-row">
          <Link
            href="/matchmaking"
            className="flex flex-1 items-center justify-center gap-2 rounded-full bg-[var(--primary)] px-6 py-4 text-xs font-bold uppercase tracking-widest text-[var(--on-primary)] shadow-lg transition hover:bg-[var(--primary-pressed)]"
          >
            <Swords className="h-4 w-4" />
            Rematch / Find Opponent
          </Link>
          <Link
            href="/dashboard"
            className="flex flex-1 items-center justify-center gap-2 rounded-full border border-[var(--stone-border)] px-6 py-4 text-xs font-bold uppercase tracking-widest transition hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:hover:bg-[var(--espresso-surface)]"
          >
            <LayoutDashboard className="h-4 w-4" />
            Return to Dashboard
          </Link>
        </div>
      </motion.div>

      <NavDock />
    </div>
  );
}

export default function ResultsPage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-screen items-center justify-center bg-[var(--background)]">
          <Loader2 className="h-8 w-8 animate-spin text-[var(--primary)]" />
        </div>
      }
    >
      <ResultsContent />
    </Suspense>
  );
}
