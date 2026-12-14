"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  Activity,
  LayoutDashboard,
  ShieldCheck,
  Swords,
  Trophy,
} from "lucide-react";
import { useAuth } from "@/components/AuthProvider";

export function TopBar() {
  const pathname = usePathname();
  const { user, profile, isAdmin, loading } = useAuth();

  if (pathname?.startsWith("/duel/")) return null;

  const links = [
    { href: "/arena", label: "AI Form Lab", icon: Activity },
    { href: "/matchmaking", label: "1v1 Duels", icon: Swords },
    { href: "/leaderboard", label: "Rankings", icon: Trophy },
    { href: "/dashboard", label: "Dashboard", icon: LayoutDashboard },
  ];

  return (
    <header className="sticky top-0 z-40 border-b border-[var(--stone-border)] bg-[var(--alabaster)]/90 backdrop-blur-md dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]/90">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-6 px-6">
        <Link href="/" className="flex items-center gap-2.5">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[var(--primary)] text-[var(--on-primary)]">
            <Swords className="h-4 w-4" strokeWidth={1.75} />
          </span>
          <span className="font-display text-lg font-semibold tracking-tight">
            RepDuels
          </span>
        </Link>

        <nav
          aria-label="Desktop Navigation"
          className="hidden items-center gap-1 md:flex"
        >
          {links.map(({ href, label, icon: Icon }) => {
            const active = pathname?.startsWith(href);
            return (
              <Link
                key={href}
                href={href}
                className={`inline-flex items-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors ${
                  active
                    ? "bg-[var(--stone-surface)] text-[var(--on-alabaster)] dark:bg-[var(--espresso-elevated)] dark:text-[var(--on-espresso)]"
                    : "text-[var(--stone-muted)] hover:text-[var(--on-alabaster)] dark:text-[var(--on-espresso)]/70 dark:hover:text-[var(--on-espresso)]"
                }`}
              >
                <Icon className="h-4 w-4" strokeWidth={1.6} />
                {label}
              </Link>
            );
          })}
          {isAdmin && (
            <Link
              href="/admin"
              className={`inline-flex items-center gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors ${
                pathname?.startsWith("/admin")
                  ? "bg-[var(--primary)]/12 text-[var(--primary)]"
                  : "text-[var(--stone-muted)] hover:text-[var(--primary)] dark:text-[var(--on-espresso)]/70"
              }`}
            >
              <ShieldCheck className="h-4 w-4" strokeWidth={1.6} />
              Admin
            </Link>
          )}
        </nav>

        <div className="flex items-center gap-3">
          {!loading && user ? (
            <Link
              href="/profile"
              className="inline-flex items-center gap-2.5 rounded-full border border-[var(--stone-border)] bg-[var(--travertine)] py-1 pl-1.5 pr-3 text-sm font-medium transition-colors hover:border-[var(--on-alabaster)]/25 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
            >
              <span className="flex h-6 w-6 items-center justify-center overflow-hidden rounded-full bg-[var(--primary)] text-xs font-semibold text-[var(--on-primary)]">
                {profile?.photoURL ? (
                  // eslint-disable-next-line @next/next/no-img-element
                  <img
                    src={profile.photoURL}
                    alt={profile.displayName}
                    className="h-full w-full object-cover"
                  />
                ) : (
                  (profile?.displayName || "A").slice(0, 1).toUpperCase()
                )}
              </span>
              <span className="hidden max-w-[120px] truncate sm:inline">
                {profile?.displayName || "Athlete"}
              </span>
              <span className="font-mono text-xs font-medium tabular-nums text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/65">
                {profile?.elo ?? 1200}
              </span>
            </Link>
          ) : (
            <Link
              href="/auth"
              className="px-2 py-1.5 text-sm font-medium text-[var(--stone-muted)] transition-colors hover:text-[var(--on-alabaster)] dark:text-[var(--on-espresso)]/75 dark:hover:text-[var(--on-espresso)]"
            >
              Sign in
            </Link>
          )}
          <Link
            href="/arena"
            className="hidden rounded-lg bg-[var(--primary)] px-4 py-2 text-sm font-medium text-[var(--on-primary)] transition-colors hover:bg-[var(--primary-pressed)] sm:inline-flex"
          >
            Train now
          </Link>
        </div>
      </div>
    </header>
  );
}
