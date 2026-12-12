"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Home, Swords, Trophy, User } from "lucide-react";

const NAV_ITEMS = [
  { href: "/", label: "Gallery", icon: Home },
  { href: "/arena", label: "Arena", icon: Swords },
  { href: "/leaderboard", label: "Rankings", icon: Trophy },
  { href: "/profile", label: "Profile", icon: User },
];

export function NavDock() {
  const pathname = usePathname();

  return (
    <nav
      aria-label="Primary Navigation"
      className="fixed bottom-6 left-1/2 z-50 -translate-x-1/2"
    >
      <div className="flex items-center gap-1 rounded-full border border-[var(--stone-border)]/70 bg-[var(--alabaster)]/80 px-3 py-2 shadow-[0_12px_36px_rgba(23,20,18,0.12)] backdrop-blur-xl dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]/80">
        {NAV_ITEMS.map(({ href, label, icon: Icon }) => {
          const isActive =
            href === "/" ? pathname === "/" : pathname?.startsWith(href);

          return (
            <Link
              key={href}
              href={href}
              className={`flex items-center gap-2 rounded-full px-4 py-2 text-xs font-bold tracking-wide transition-all duration-200 ${
                isActive
                  ? "bg-[var(--primary)] text-[var(--on-primary)] shadow-sm"
                  : "text-[var(--stone-muted)] hover:bg-[var(--travertine)] hover:text-[var(--on-alabaster)] dark:text-[var(--on-espresso)]/70 dark:hover:bg-[var(--espresso)] dark:hover:text-[var(--on-espresso)]"
              }`}
            >
              <Icon className="h-4 w-4" strokeWidth={2} />
              <span className="hidden sm:inline">{label}</span>
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
