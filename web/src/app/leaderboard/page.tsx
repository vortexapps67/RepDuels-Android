"use client";

import { useEffect, useState } from "react";
import { collection, getDocs, limit, orderBy, query } from "firebase/firestore";
import { Globe, Medal, Trophy } from "lucide-react";
import { firestore } from "@/lib/firebase";
import type { LeaderboardEntry, UserProfile } from "@/lib/types";

type RankingScope = "global" | "weekly" | "monthly" | "country";

const COUNTRIES = [
  "All Countries",
  "United States",
  "United Kingdom",
  "Canada",
  "India",
  "Japan",
  "Germany",
  "Brazil",
  "Australia",
];

export default function LeaderboardPage() {
  const [scope, setScope] = useState<RankingScope>("global");
  const [countryFilter, setCountryFilter] = useState("All Countries");
  const [entries, setEntries] = useState<(LeaderboardEntry & { country?: string })[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadLeaderboard = async () => {
      setLoading(true);
      try {
        const snap = await getDocs(
          query(collection(firestore, "users"), orderBy("elo", "desc"), limit(50))
        );
        const list = snap.docs.map((d, idx) => {
          const data = d.data() as UserProfile & { country?: string };
          return {
            uid: data.uid || d.id,
            displayName: data.displayName || "Athlete",
            photoURL: data.photoURL,
            country: data.country || "Global",
            elo: data.elo ?? 1200,
            wins: data.wins ?? 0,
            losses: data.losses ?? 0,
            totalReps: data.totalReps ?? 0,
            rankTitle: data.rankTitle || "Challenger",
            rank: idx + 1,
          };
        });
        setEntries(list);
      } catch {
        setEntries([]);
      } finally {
        setLoading(false);
      }
    };

    loadLeaderboard();
  }, [scope]);

  const filtered = entries.filter((e) => {
    if (scope === "country" && countryFilter !== "All Countries") {
      return e.country === countryFilter;
    }
    return true;
  });

  return (
    <div className="mx-auto max-w-5xl px-6 py-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
            Verified Standings
          </p>
          <h1 className="mt-1 font-serif text-4xl font-bold">
            Global Leaderboard
          </h1>
        </div>

        {/* Scope Tabs */}
        <div className="flex flex-wrap items-center gap-1.5 rounded-full border border-[var(--stone-border)] bg-[var(--travertine)] p-1 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          {(["global", "weekly", "monthly", "country"] as RankingScope[]).map((tab) => (
            <button
              key={tab}
              type="button"
              onClick={() => setScope(tab)}
              className={`rounded-full px-4 py-1.5 text-xs font-bold uppercase tracking-wider transition-colors ${
                scope === tab
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "text-[var(--stone-muted)] hover:text-[var(--on-alabaster)] dark:text-[var(--on-espresso)]/70"
              }`}
            >
              {tab}
            </button>
          ))}
        </div>
      </div>

      {scope === "country" && (
        <div className="mt-5 flex items-center gap-3">
          <Globe className="h-4 w-4 text-[var(--primary)]" />
          <select
            value={countryFilter}
            onChange={(e) => setCountryFilter(e.target.value)}
            className="rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-4 py-2 text-xs font-bold dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
          >
            {COUNTRIES.map((c) => (
              <option key={c} value={c}>
                {c}
              </option>
            ))}
          </select>
        </div>
      )}

      {/* Rankings Table */}
      <div className="mt-8 overflow-hidden rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
        {loading ? (
          <div className="p-12 text-center text-sm text-[var(--stone-muted)]">
            Loading verified standings...
          </div>
        ) : filtered.length === 0 ? (
          <div className="p-12 text-center">
            <Trophy className="mx-auto h-10 w-10 text-[var(--stone-muted)]" />
            <p className="mt-3 font-serif text-2xl font-bold">No athletes ranked yet</p>
            <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
              Complete a ranked duel to appear on the leaderboard.
            </p>
          </div>
        ) : (
          <div className="divide-y divide-[var(--stone-border)] dark:divide-[var(--espresso-border)]">
            {filtered.map((athlete, idx) => {
              const total = athlete.wins + athlete.losses;
              const winRate = total > 0 ? Math.round((athlete.wins / total) * 100) : 0;
              return (
                <div
                  key={athlete.uid}
                  className="flex flex-wrap items-center justify-between gap-4 px-6 py-4 transition-colors hover:bg-[var(--alabaster)]/60 dark:hover:bg-[var(--espresso)]/50"
                >
                  <div className="flex items-center gap-4">
                    <span
                      className={`flex h-9 w-9 items-center justify-center rounded-full font-mono text-xs font-bold ${
                        idx < 3
                          ? "bg-[var(--primary)] text-[var(--on-primary)]"
                          : "bg-[var(--alabaster)] text-[var(--stone-muted)] dark:bg-[var(--espresso)]"
                      }`}
                    >
                      {idx < 3 ? <Medal className="h-4 w-4" /> : `#${idx + 1}`}
                    </span>
                    <div>
                      <p className="font-bold">{athlete.displayName}</p>
                      <p className="text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                        {athlete.rankTitle} • {athlete.country}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-6 text-right">
                    <div>
                      <p className="font-mono text-xs font-bold tabular-nums">
                        {winRate}%
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-[var(--stone-muted)]">
                        Win Rate
                      </p>
                    </div>
                    <div>
                      <p className="font-mono text-xs font-bold tabular-nums">
                        {athlete.wins}
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-[var(--stone-muted)]">
                        Wins
                      </p>
                    </div>
                    <div>
                      <p className="font-mono text-xs font-bold tabular-nums">
                        {athlete.totalReps.toLocaleString()}
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-[var(--stone-muted)]">
                        Reps
                      </p>
                    </div>
                    <div className="min-w-[68px]">
                      <p className="font-mono text-base font-bold tabular-nums text-[var(--primary)]">
                        {athlete.elo}
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-[var(--stone-muted)]">
                        ELO
                      </p>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
