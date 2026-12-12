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
  Award,
  Flame,
  LogIn,
  Settings,
  ShieldCheck,
  Swords,
  Trophy,
  User,
} from "lucide-react";
import { auth, firestore } from "@/lib/firebase";
import type { MatchResult, UserProfile } from "@/lib/types";

export default function ProfilePage() {
  const [profile, setProfile] = useState<(UserProfile & { country?: string }) | null>(null);
  const [matches, setMatches] = useState<MatchResult[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (user) => {
      if (!user) {
        setProfile(null);
        setLoading(false);
        return;
      }

      try {
        const snap = await getDoc(doc(firestore, "users", user.uid));
        if (snap.exists()) {
          setProfile(snap.data() as UserProfile & { country?: string });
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
          query(collection(firestore, "matches"), orderBy("completedAt", "desc"), limit(20))
        );
        const all = matchesSnap.docs.map((d) => d.data() as MatchResult);
        setMatches(all.filter((m) => m.players?.some((p) => p.uid === user.uid)));
      } catch {
        // Ignore if collections are not yet populated
      } finally {
        setLoading(false);
      }
    });

    return () => unsub();
  }, []);

  if (loading) {
    return (
      <div className="mx-auto max-w-5xl px-6 py-16 text-center text-sm text-[var(--stone-muted)]">
        Loading athlete profile...
      </div>
    );
  }

  if (!profile) {
    return (
      <div className="mx-auto max-w-xl px-6 py-20 text-center">
        <User className="mx-auto h-12 w-12 text-[var(--primary)]" />
        <h1 className="mt-4 font-serif text-4xl font-bold">Athlete Profile</h1>
        <p className="mt-2 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
          Sign in to view your verified match history, ELO progression, and unlocked badges.
        </p>
        <Link
          href="/auth"
          className="mt-6 inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-7 py-3 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)]"
        >
          <LogIn className="h-4 w-4" />
          Sign In / Sign Up
        </Link>
      </div>
    );
  }

  const totalMatches = profile.wins + profile.losses + profile.draws;
  const winRate = totalMatches > 0 ? Math.round((profile.wins / totalMatches) * 100) : 0;

  const badges = [
    {
      id: "first_duel",
      title: "First Blood",
      desc: "Complete your first AI-judged duel",
      unlocked: totalMatches >= 1,
      icon: Swords,
    },
    {
      id: "century",
      title: "Century Club",
      desc: "Record 100+ verified reps",
      unlocked: profile.totalReps >= 100,
      icon: ShieldCheck,
    },
    {
      id: "streak_3",
      title: "Unbroken",
      desc: "Achieve a 3-duel win streak",
      unlocked: profile.bestStreak >= 3,
      icon: Flame,
    },
    {
      id: "elo_1400",
      title: "Contender",
      desc: "Reach 1400+ ELO rating",
      unlocked: profile.elo >= 1400,
      icon: Trophy,
    },
  ];

  return (
    <div className="mx-auto max-w-5xl px-6 py-10">
      {/* Profile Header */}
      <div className="flex flex-wrap items-center justify-between gap-6 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-8 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
        <div className="flex items-center gap-5">
          <div className="flex h-20 w-20 items-center justify-center overflow-hidden rounded-full border-2 border-[var(--primary)] bg-[var(--alabaster)] dark:bg-[var(--espresso)]">
            {profile.photoURL ? (
              // eslint-disable-next-line @next/next/no-img-element
              <img
                src={profile.photoURL}
                alt={profile.displayName}
                className="h-full w-full object-cover"
              />
            ) : (
              <User className="h-8 w-8 text-[var(--primary)]" />
            )}
          </div>
          <div>
            <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
              {profile.rankTitle}
            </p>
            <h1 className="mt-1 font-serif text-3xl font-bold sm:text-4xl">
              {profile.displayName}
            </h1>
            <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
              {profile.country || "Global"} • {profile.elo} ELO
            </p>
          </div>
        </div>

        <Link
          href="/settings"
          className="inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] bg-[var(--alabaster)] px-5 py-2.5 text-xs font-bold uppercase tracking-wider hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
        >
          <Settings className="h-4 w-4" />
          Account Settings
        </Link>
      </div>

      {/* Stats */}
      <div className="mt-6 grid grid-cols-2 gap-4 sm:grid-cols-4">
        {[
          { label: "Wins / Losses", value: `${profile.wins} / ${profile.losses}` },
          { label: "Win Rate", value: `${winRate}%` },
          { label: "Verified Reps", value: profile.totalReps.toLocaleString() },
          { label: "Best Streak", value: `${profile.bestStreak}` },
        ].map((stat) => (
          <div
            key={stat.label}
            className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
          >
            <p className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
              {stat.label}
            </p>
            <p className="mt-2 font-mono text-2xl font-bold tabular-nums">
              {stat.value}
            </p>
          </div>
        ))}
      </div>

      {/* Achievement Badges */}
      <div className="mt-8">
        <div className="flex items-center gap-2">
          <Award className="h-5 w-5 text-[var(--primary)]" />
          <h2 className="font-serif text-2xl font-bold">Achievement Badges</h2>
        </div>
        <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {badges.map(({ id, title, desc, unlocked, icon: Icon }) => (
            <div
              key={id}
              className={`rounded-2xl border p-5 transition-opacity ${
                unlocked
                  ? "border-[var(--primary)]/50 bg-[var(--travertine)] dark:bg-[var(--espresso-surface)]"
                  : "border-[var(--stone-border)] bg-[var(--alabaster)] opacity-55 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
              }`}
            >
              <Icon
                className={`h-6 w-6 ${
                  unlocked ? "text-[var(--primary)]" : "text-[var(--stone-muted)]"
                }`}
              />
              <h3 className="mt-3 font-serif text-lg font-bold">{title}</h3>
              <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                {desc}
              </p>
            </div>
          ))}
        </div>
      </div>

      {/* Match History */}
      <div className="mt-8 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
        <h2 className="font-serif text-2xl font-bold">Match History</h2>
        {matches.length === 0 ? (
          <p className="mt-4 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            No completed duels yet.
          </p>
        ) : (
          <div className="mt-4 space-y-3">
            {matches.map((m) => {
              const me = m.players.find((p) => p.uid === profile.uid);
              const won = m.winnerUid === profile.uid;
              return (
                <div
                  key={m.matchId}
                  className="flex items-center justify-between rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-3 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                >
                  <div>
                    <p className="text-sm font-bold capitalize">
                      {m.exercise.replace("_", " ")} • {m.mode}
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
                    {won ? "WIN" : m.winnerUid === "draw" ? "DRAW" : "LOSS"}
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
