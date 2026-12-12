"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import {
  Activity,
  ArrowRight,
  Award,
  Camera,
  Flame,
  Globe,
  ShieldCheck,
  Swords,
  Trophy,
  Zap,
} from "lucide-react";

const SAMPLE_LEADERS = [
  { rank: 1, name: "Aurelia Vance", country: "US", elo: 2140, reps: 14820, winRate: "84%" },
  { rank: 2, name: "Kenji Takahashi", country: "JP", elo: 2095, reps: 13410, winRate: "81%" },
  { rank: 3, name: "Mateo Silva", country: "BR", elo: 2030, reps: 12190, winRate: "78%" },
];

export default function LandingPage() {
  const [leftReps, setLeftReps] = useState(24);
  const [rightReps, setRightReps] = useState(22);
  const [timeLeft, setTimeLeft] = useState(38);

  useEffect(() => {
    const timer = setInterval(() => {
      setTimeLeft((prev) => (prev <= 1 ? 45 : prev - 1));
      setLeftReps((prev) => (prev >= 45 ? 18 : prev + (Math.random() > 0.45 ? 1 : 0)));
      setRightReps((prev) => (prev >= 44 ? 16 : prev + (Math.random() > 0.5 ? 1 : 0)));
    }, 1100);
    return () => clearInterval(timer);
  }, []);

  return (
    <div className="min-h-screen bg-[var(--alabaster)] text-[var(--on-alabaster)] dark:bg-[var(--espresso)] dark:text-[var(--on-espresso)]">
      {/* Top Bar */}
      <header className="sticky top-0 z-40 border-b border-[var(--stone-border)]/70 bg-[var(--alabaster)]/85 backdrop-blur-md dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]/85">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <Link href="/" className="flex items-center gap-2.5">
            <span className="flex h-8 w-8 items-center justify-center rounded-full bg-[var(--primary)] text-[var(--on-primary)]">
              <Swords className="h-4 w-4" />
            </span>
            <span className="font-serif text-xl font-bold tracking-tight">
              REP<span className="text-[var(--primary)]">DUELS</span>
            </span>
          </Link>

          <div className="flex items-center gap-3">
            <Link
              href="/leaderboard"
              className="hidden text-xs font-bold uppercase tracking-widest text-[var(--stone-muted)] transition-colors hover:text-[var(--on-alabaster)] sm:inline-block dark:text-[var(--on-espresso)]/70 dark:hover:text-[var(--on-espresso)]"
            >
              Rankings
            </Link>
            <Link
              href="/auth"
              className="rounded-full border border-[var(--stone-border)] px-4 py-2 text-xs font-bold uppercase tracking-wider transition-colors hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:hover:bg-[var(--espresso-surface)]"
            >
              Login / Sign Up
            </Link>
            <Link
              href="/matchmaking"
              className="rounded-full bg-[var(--primary)] px-4 py-2 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] transition-colors hover:bg-[var(--primary-pressed)]"
            >
              Start Duelling
            </Link>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="mx-auto max-w-6xl px-6 pb-20 pt-14 md:pt-20">
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <motion.div
            initial={{ opacity: 0, y: 18 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5 }}
            className="lg:col-span-7"
          >
            <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] bg-[var(--travertine)] px-3.5 py-1.5 text-xs font-bold uppercase tracking-widest text-[var(--stone-muted)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)] dark:text-[var(--on-espresso)]/80">
              <Camera className="h-3.5 w-3.5 text-[var(--primary)]" />
              AI-Judged 1v1 Bodyweight Arena
            </div>

            <h1 className="font-serif text-5xl font-bold leading-[1.05] tracking-tight sm:text-6xl lg:text-7xl">
              Every Rep{" "}
              <span className="italic text-[var(--primary)]">Verified.</span>
              <br />
              Every Duel Earned.
            </h1>

            <p className="mt-6 max-w-xl text-base leading-relaxed text-[var(--stone-muted)] sm:text-lg dark:text-[var(--on-espresso)]/75">
              REPDUELS turns your camera into an impartial, real-time athletic
              judge. Compete head-to-head in pushups, squats, situps, and
              jumping jacks with live computer-vision form scoring and global
              ELO rankings.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-4">
              <Link
                href="/matchmaking"
                className="inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-7 py-3.5 text-sm font-bold uppercase tracking-wider text-[var(--on-primary)] shadow-lg shadow-[var(--primary)]/20 transition-all hover:bg-[var(--primary-pressed)]"
              >
                Start Duelling
                <ArrowRight className="h-4 w-4" />
              </Link>
              <Link
                href="/dashboard"
                className="inline-flex items-center gap-2 rounded-full border border-[var(--stone-border)] bg-[var(--travertine)]/60 px-7 py-3.5 text-sm font-bold uppercase tracking-wider transition-colors hover:bg-[var(--travertine)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)] dark:hover:bg-[var(--espresso-border)]"
              >
                Athlete Dashboard
              </Link>
            </div>

            <div className="mt-10 grid grid-cols-3 gap-6 border-t border-[var(--stone-border)] pt-8 dark:border-[var(--espresso-border)]">
              <div>
                <p className="font-mono text-2xl font-bold tabular-nums">100%</p>
                <p className="mt-1 text-xs uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                  On-Device CV
                </p>
              </div>
              <div>
                <p className="font-mono text-2xl font-bold tabular-nums">60fps</p>
                <p className="mt-1 text-xs uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                  Pose Tracking
                </p>
              </div>
              <div>
                <p className="font-mono text-2xl font-bold tabular-nums">1v1</p>
                <p className="mt-1 text-xs uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                  Live ELO Duels
                </p>
              </div>
            </div>
          </motion.div>

          {/* Animated 1v1 Duel Preview */}
          <motion.div
            initial={{ opacity: 0, scale: 0.96 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ duration: 0.55, delay: 0.1 }}
            className="lg:col-span-5"
          >
            <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 shadow-2xl dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
              <div className="flex items-center justify-between border-b border-[var(--stone-border)] pb-3 dark:border-[var(--espresso-border)]">
                <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
                  <span className="h-2 w-2 animate-pulse rounded-full bg-[var(--primary)]" />
                  Live Ranked Duel
                </span>
                <span className="font-mono text-xs font-bold tabular-nums text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                  00:{timeLeft.toString().padStart(2, "0")} • PUSHUPS
                </span>
              </div>

              <div className="mt-5 grid grid-cols-2 gap-4">
                {/* Player 1 */}
                <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] p-4 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      YOU
                    </span>
                    <span className="rounded-full bg-[var(--success)]/15 px-2 py-0.5 font-mono text-[10px] font-bold text-[var(--success)]">
                      98% FORM
                    </span>
                  </div>
                  <p className="mt-3 font-mono text-4xl font-bold tabular-nums text-[var(--primary)]">
                    {leftReps}
                  </p>
                  <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Verified Reps
                  </p>
                </div>

                {/* Player 2 */}
                <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] p-4 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      K. TAKAHASHI
                    </span>
                    <span className="rounded-full bg-[var(--ochre)]/15 px-2 py-0.5 font-mono text-[10px] font-bold text-[var(--ochre)]">
                      95% FORM
                    </span>
                  </div>
                  <p className="mt-3 font-mono text-4xl font-bold tabular-nums">
                    {rightReps}
                  </p>
                  <p className="mt-1 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    Verified Reps
                  </p>
                </div>
              </div>

              <div className="mt-4 rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] p-3.5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                    AI Pose Lock
                  </span>
                  <span className="font-mono font-bold text-[var(--success)]">
                    ELBOW 89° • FULL ROM
                  </span>
                </div>
                <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-[var(--travertine)] dark:bg-[var(--espresso-surface)]">
                  <motion.div
                    className="h-full bg-[var(--primary)]"
                    animate={{ width: `${Math.min(100, (leftReps / 45) * 100)}%` }}
                    transition={{ duration: 0.4 }}
                  />
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </section>

      {/* How It Works */}
      <section className="border-y border-[var(--stone-border)] bg-[var(--travertine)]/50 py-20 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/40">
        <div className="mx-auto max-w-6xl px-6">
          <div className="mb-12 max-w-2xl">
            <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
              The Protocol
            </p>
            <h2 className="mt-2 font-serif text-3xl font-bold sm:text-4xl">
              How a RepDuel Works
            </h2>
          </div>

          <div className="grid gap-6 md:grid-cols-3">
            {[
              {
                step: "01",
                title: "Enter Matchmaking",
                desc: "Select your discipline — Pushups, Squats, Situps, or Jumping Jacks — and get paired with an athlete at your ELO.",
                icon: Swords,
              },
              {
                step: "02",
                title: "AI Pose Verification",
                desc: "On-device MediaPipe vision tracks 33 body landmarks in real time, counting only full-range, clean-form reps.",
                icon: Camera,
              },
              {
                step: "03",
                title: "Claim ELO & Rank",
                desc: "Win duels to climb global, weekly, monthly, and country leaderboards with verified match history.",
                icon: Trophy,
              },
            ].map(({ step, title, desc, icon: Icon }) => (
              <div
                key={step}
                className="rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
              >
                <div className="flex items-center justify-between">
                  <span className="font-mono text-xs font-bold text-[var(--primary)]">
                    STEP {step}
                  </span>
                  <Icon className="h-5 w-5 text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60" />
                </div>
                <h3 className="mt-4 font-serif text-2xl font-bold">{title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                  {desc}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="mx-auto max-w-6xl px-6 py-20">
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[
            {
              title: "Zero Video Upload",
              desc: "Pose estimation runs locally in your browser. Your camera feed never leaves your device.",
              icon: ShieldCheck,
            },
            {
              title: "Form-Weighted Scoring",
              desc: "Half-reps are rejected. Depth, alignment, and tempo determine your form score.",
              icon: Activity,
            },
            {
              title: "Global Competition",
              desc: "Represent your country and compete across Global, Weekly, and Monthly divisions.",
              icon: Globe,
            },
            {
              title: "Streak Multipliers",
              desc: "Build win streaks to unlock athlete badges and accelerate your ELO climb.",
              icon: Flame,
            },
          ].map(({ title, desc, icon: Icon }) => (
            <div
              key={title}
              className="rounded-2xl border border-[var(--stone-border)] p-6 dark:border-[var(--espresso-border)]"
            >
              <Icon className="h-6 w-6 text-[var(--primary)]" />
              <h3 className="mt-4 font-serif text-xl font-bold">{title}</h3>
              <p className="mt-2 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                {desc}
              </p>
            </div>
          ))}
        </div>
      </section>

      {/* Leaderboard Preview */}
      <section className="mx-auto max-w-6xl px-6 pb-20">
        <div className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-8 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
                Global Standings
              </p>
              <h2 className="mt-1 font-serif text-3xl font-bold">
                Top Ranked Athletes
              </h2>
            </div>
            <Link
              href="/leaderboard"
              className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[var(--primary)] hover:underline"
            >
              View Full Leaderboard
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          <div className="mt-6 space-y-3">
            {SAMPLE_LEADERS.map((athlete) => (
              <div
                key={athlete.rank}
                className="flex items-center justify-between rounded-2xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-5 py-3.5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
              >
                <div className="flex items-center gap-4">
                  <span className="flex h-8 w-8 items-center justify-center rounded-full bg-[var(--travertine)] font-mono text-xs font-bold dark:bg-[var(--espresso-surface)]">
                    #{athlete.rank}
                  </span>
                  <div>
                    <p className="font-bold">{athlete.name}</p>
                    <p className="text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      {athlete.country} • {athlete.winRate} Win Rate
                    </p>
                  </div>
                </div>
                <div className="text-right">
                  <p className="font-mono text-base font-bold tabular-nums text-[var(--primary)]">
                    {athlete.elo} ELO
                  </p>
                  <p className="font-mono text-xs tabular-nums text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                    {athlete.reps.toLocaleString()} reps
                  </p>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Final CTA */}
      <section className="mx-auto max-w-4xl px-6 pb-16 text-center">
        <Award className="mx-auto h-10 w-10 text-[var(--primary)]" />
        <h2 className="mt-4 font-serif text-4xl font-bold sm:text-5xl">
          Step Into the Arena
        </h2>
        <p className="mx-auto mt-3 max-w-lg text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
          Create your athlete profile in seconds and prove your form against
          competitors worldwide.
        </p>
        <div className="mt-7 flex justify-center gap-4">
          <Link
            href="/matchmaking"
            className="inline-flex items-center gap-2 rounded-full bg-[var(--primary)] px-8 py-3.5 text-sm font-bold uppercase tracking-wider text-[var(--on-primary)] transition-colors hover:bg-[var(--primary-pressed)]"
          >
            <Zap className="h-4 w-4" />
            Start Duelling
          </Link>
        </div>
      </section>
    </div>
  );
}
