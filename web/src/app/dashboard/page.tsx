"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { onAuthStateChanged } from "firebase/auth";
import {
  collection,
  doc,
  getDoc,
  getDocs,
  limit,
  orderBy,
  query,
} from "firebase/firestore";
import {
  Activity,
  ArrowRight,
  Flame,
  LogIn,
  Settings,
  Swords,
  Trophy,
  Zap,
} from "lucide-react";
import { auth, firestore } from "@/lib/firebase";
import type { LeaderboardEntry, MatchResult, UserProfile } from "@/lib/types";

export default function DashboardPage() {
  const [profile, setProfile] = useState<(UserProfile & { country?: string }) | null>(null);
  const [recentMatches, setRecentMatches] = useState<MatchResult[]>([]);
  const [topLeaders, setTopLeaders] = useState<LeaderboardEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [isSignedIn, setIsSignedIn] = useState(false);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (user) => {
      setIsSignedIn(!!user);
      try {
        if (user) {
          const userSnap = await getDoc(doc(firestore, "users", user.uid));
          if (userSnap.exists()) {
            setProfile(userSnap.data() as UserProfile & { country?: string });
          } else {
            setProfile({
              uid: user.uid,
              displayName: user.displayName || "Athlete",
              email: user.email || "",
              photoURL: user.photoURL || "",
              elo: 1200,
              wins: 0,
              losses: 0,
              draws: 0,
              totalReps: 0,
              streak: 0,
              bestStreak: 0,
              rankTitle: "Bronze Challenger",
              createdAt: Date.now(),
              updatedAt: Date.now(),
            });
          }

          const matchesSnap = await getDocs(
            query(
              collection(firestore, "matches"),
              orderBy("completedAt", "desc"),
              limit(6)
            )
          );
          const allMatches = matchesSnap.docs.map((d) => d.data() as MatchResult);
          setRecentMatches(
            allMatches.filter((m) => m.players?.some((p) => p.uid === user.uid)).slice(0, 5)
          );
        }

        const leadersSnap = await getDocs(
          query(collection(firestore, "users"), orderBy("elo", "desc"), limit(5))
        );
        const leaders: LeaderboardEntry[] = leadersSnap.docs.map((d, idx) => {
          const data = d.data() as UserProfile;
          return {
            uid: data.uid || d.id,
            displayName: data.displayName || "Athlete",
            photoURL: data.photoURL,
            elo: data.elo ?? 1200,
            wins: data.wins ?? 0,
            losses: data.losses ?? 0,
            totalReps: data.totalReps ?? 0,
            rankTitle: data.rankTitle || "Challenger",
            rank: idx + 1,
          };
        });
        setTopLeaders(leaders);
      } catch {
        // Gracefully handle empty/uninitialized Firestore collections
      } finally {
        setLoading(false);
      }
    });

    return () => unsub();
  }, []);

  const totalMatches = profile ? profile.wins + profile.losses + profile.draws : 0;
  const winRate =
    totalMatches > 0 && profile
      ? Math.round((profile.wins / totalMatches) * 100)
      : 0;

  return (
    <div className="mx-auto max-w-6xl px-6 py-10">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
            Athlete Command
          </p>
          <h1 className="mt-1 font-serif text-4xl font-bold">
            {profile ? `Welcome, ${profile.displayName}` : "Athlete Dashboard"}
          </h1>
        </div>

        <div className="flex items-center gap-3">
          <Link
            href="/settings"
            className="inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] px-4 py-2.5 text-xs font-bold uppercase tracking-wider transition-colors hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:hover:bg-[var(--espresso-surface)]"
          >
            <Settings className="h-4 w-4" />
            Settings
          </Link>
          <Link
            href="/matchmaking"
            className="inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-6 py-2.5 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] shadow-md transition-colors hover:bg-[var(--primary-pressed)]"
          >
            <Zap className="h-4 w-4" />
            Quick Match
          </Link>
        </div>
      </div>

      {!isSignedIn && !loading && (
        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div>
            <h2 className="font-serif text-2xl font-bold">Sign in to track your ELO</h2>
            <p className="mt-1 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
              Create your athlete profile to save verified reps, win streaks, and global rankings.
            </p>
          </div>
          <Link
            href="/auth"
            className="inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-6 py-3 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] hover:bg-[var(--primary-pressed)]"
          >
            <LogIn className="h-4 w-4" />
            Login / Sign Up
          </Link>
        </div>
      )}

      {/* Profile Summary & Stats Grid */}
      <div className="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Current ELO
          </p>
          <p className="mt-2 font-mono text-3xl font-bold tabular-nums text-[var(--primary)]">
            {profile?.elo ?? 1200}
          </p>
          <p className="mt-1 text-xs font-medium text-[var(--ochre)]">
            {profile?.rankTitle ?? "Bronze Challenger"}
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Total Matches
          </p>
          <p className="mt-2 font-mono text-3xl font-bold tabular-nums">
            {totalMatches}
          </p>
          <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            {profile?.wins ?? 0}W / {profile?.losses ?? 0}L
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Win Rate
          </p>
          <p className="mt-2 font-mono text-3xl font-bold tabular-nums text-[var(--success)]">
            {winRate}%
          </p>
          <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Ranked &amp; Casual
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Verified Reps
          </p>
          <p className="mt-2 font-mono text-3xl font-bold tabular-nums">
            {(profile?.totalReps ?? 0).toLocaleString()}
          </p>
          <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            AI Pose Verified
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Win Streak
          </p>
          <p className="mt-2 flex items-center gap-1.5 font-mono text-3xl font-bold tabular-nums">
            <Flame className="h-6 w-6 text-[var(--primary)]" />
            {profile?.streak ?? 0}
          </p>
          <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Best: {profile?.bestStreak ?? 0}
          </p>
        </div>
      </div>

      {/* Main Content Grid */}
      <div className="mt-8 grid gap-8 lg:grid-cols-12">
        {/* Recent Matches */}
        <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 lg:col-span-7 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Activity className="h-5 w-5 text-[var(--primary)]" />
              <h2 className="font-serif text-2xl font-bold">Recent Matches</h2>
            </div>
            <Link
              href="/profile"
              className="text-xs font-bold uppercase tracking-wider text-[var(--primary)] hover:underline"
            >
              Full History
            </Link>
          </div>

          {recentMatches.length === 0 ? (
            <div className="mt-6 rounded-2xl border border-dashed border-[var(--stone-border)] p-8 text-center dark:border-[var(--espresso-border)]">
              <Swords className="mx-auto h-8 w-8 text-[var(--stone-muted)]" />
              <p className="mt-3 font-serif text-xl font-bold">No duels recorded yet</p>
              <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                Enter matchmaking to complete your first AI-judged duel.
              </p>
              <Link
                href="/matchmaking"
                className="mt-4 inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-5 py-2.5 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)]"
              >
                Find Opponent
              </Link>
            </div>
          ) : (
            <div className="mt-5 space-y-3">
              {recentMatches.map((match) => {
                const me = match.players.find((p) => p.uid === profile?.uid);
                const won = match.winnerUid === profile?.uid;
                return (
                  <div
                    key={match.matchId}
                    className="flex items-center justify-between rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-3 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                  >
                    <div>
                      <p className="text-sm font-bold capitalize">
                        {match.exercise.replace("_", " ")} • {match.mode}
                      </p>
                      <p className="text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                        {me?.reps ?? 0} reps • {me?.formScore ?? 0}% form
                      </p>
                    </div>
                    <span
                      className={`rounded-full px-3 py-1 font-mono text-xs font-bold ${
                        won
                          ? "bg-[var(--success)]/15 text-[var(--success)]"
                          : "bg-[var(--error)]/15 text-[var(--error)]"
                      }`}
                    >
                      {won ? "WIN" : match.winnerUid === "draw" ? "DRAW" : "LOSS"}
                    </span>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Leaderboard Preview */}
        <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 lg:col-span-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Trophy className="h-5 w-5 text-[var(--primary)]" />
              <h2 className="font-serif text-2xl font-bold">Leaderboard</h2>
            </div>
            <Link
              href="/leaderboard"
              className="inline-flex items-center gap-1 text-xs font-bold uppercase tracking-wider text-[var(--primary)] hover:underline"
            >
              All <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          <div className="mt-5 space-y-2.5">
            {topLeaders.length === 0 ? (
              <p className="py-8 text-center text-xs text-[var(--stone-muted)]">
                No ranked athletes yet. Be the first to set the standard.
              </p>
            ) : (
              topLeaders.map((entry) => (
                <div
                  key={entry.uid}
                  className="flex items-center justify-between rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-3 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                >
                  <div className="flex items-center gap-3">
                    <span className="font-mono text-xs font-bold text-[var(--primary)]">
                      #{entry.rank}
                    </span>
                    <div>
                      <p className="text-sm font-bold">{entry.displayName}</p>
                      <p className="text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                        {entry.wins}W • {entry.totalReps.toLocaleString()} reps
                      </p>
                    </div>
                  </div>
                  <span className="font-mono text-sm font-bold tabular-nums">
                    {entry.elo}
                  </span>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
