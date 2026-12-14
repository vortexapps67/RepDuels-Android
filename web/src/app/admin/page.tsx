"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import {
  collection,
  doc,
  getDocs,
  limit,
  orderBy,
  query,
  updateDoc,
} from "firebase/firestore";
import { get, ref, remove } from "firebase/database";
import {
  Activity,
  Ban,
  CheckCircle2,
  Loader2,
  RefreshCw,
  Search,
  ShieldAlert,
  ShieldCheck,
  Swords,
  Trash2,
  Users,
} from "lucide-react";
import { useAuth } from "@/components/AuthProvider";
import { database, firestore } from "@/lib/firebase";
import type { MatchResult, UserProfile, WorkoutSession } from "@/lib/types";
import type { DuelRoomState } from "@/lib/multiplayer/duelRoom";

interface HealthStatus {
  ok: boolean;
  firebaseConfigured: boolean;
  rtdbConfigured: boolean;
  nvidiaConfigured: boolean;
  adminEmailsConfigured: boolean;
}

export default function AdminPanelPage() {
  const { user, loading: authLoading, isAdmin } = useAuth();

  const [users, setUsers] = useState<UserProfile[]>([]);
  const [matches, setMatches] = useState<MatchResult[]>([]);
  const [workouts, setWorkouts] = useState<WorkoutSession[]>([]);
  const [rooms, setRooms] = useState<DuelRoomState[]>([]);
  const [health, setHealth] = useState<HealthStatus | null>(null);

  const [loadingData, setLoadingData] = useState(true);
  const [searchQuery, setSearchQuery] = useState("");
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [busyUid, setBusyUid] = useState<string | null>(null);

  const loadAdminData = useCallback(async () => {
    setLoadingData(true);
    try {
      const [usersSnap, matchesSnap, workoutsSnap, roomsSnap, healthRes] =
        await Promise.all([
          getDocs(query(collection(firestore, "users"), orderBy("elo", "desc"), limit(100))),
          getDocs(
            query(collection(firestore, "matches"), orderBy("completedAt", "desc"), limit(25))
          ),
          getDocs(
            query(collection(firestore, "workouts"), orderBy("createdAt", "desc"), limit(25))
          ),
          get(ref(database, "duels")).catch(() => null),
          fetch("/api/admin?action=health").then((r) => (r.ok ? r.json() : null)),
        ]);

      setUsers(usersSnap.docs.map((d) => ({ ...(d.data() as UserProfile), uid: d.id })));
      setMatches(matchesSnap.docs.map((d) => d.data() as MatchResult));
      setWorkouts(
        workoutsSnap.docs.map((d) => ({
          id: d.id,
          ...(d.data() as Omit<WorkoutSession, "id">),
        }))
      );

      if (roomsSnap && roomsSnap.exists()) {
        const val = roomsSnap.val() as Record<string, DuelRoomState>;
        setRooms(Object.values(val || {}));
      } else {
        setRooms([]);
      }

      if (healthRes) setHealth(healthRes as HealthStatus);
    } catch (err) {
      setStatusMsg(
        err instanceof Error ? err.message : "Failed to load admin data."
      );
    } finally {
      setLoadingData(false);
    }
  }, []);

  useEffect(() => {
    if (authLoading || !user || !isAdmin) return;
    let active = true;
    Promise.resolve().then(() => {
      if (active) void loadAdminData();
    });
    return () => {
      active = false;
    };
  }, [authLoading, user, isAdmin, loadAdminData]);

  const filteredUsers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return users;
    return users.filter(
      (u) =>
        u.displayName?.toLowerCase().includes(q) ||
        u.email?.toLowerCase().includes(q) ||
        u.uid.toLowerCase().includes(q)
    );
  }, [users, searchQuery]);

  const totalReps = useMemo(
    () => users.reduce((sum, u) => sum + (u.totalReps || 0), 0),
    [users]
  );

  const handleAdjustElo = async (uid: string, delta: number) => {
    const target = users.find((u) => u.uid === uid);
    if (!target) return;
    setBusyUid(uid);
    const nextElo = Math.max(100, (target.elo || 1200) + delta);
    const now = new Date().getTime();
    try {
      await updateDoc(doc(firestore, "users", uid), {
        elo: nextElo,
        updatedAt: now,
      });
      setUsers((prev) =>
        prev.map((u) => (u.uid === uid ? { ...u, elo: nextElo } : u))
      );
      setStatusMsg(`Updated ${target.displayName} ELO to ${nextElo}.`);
    } catch (err) {
      setStatusMsg(err instanceof Error ? err.message : "Failed to update ELO.");
    } finally {
      setBusyUid(null);
    }
  };

  const handleToggleRole = async (uid: string) => {
    const target = users.find((u) => u.uid === uid);
    if (!target) return;
    setBusyUid(uid);
    const nextRole = target.role === "admin" ? "user" : "admin";
    try {
      await updateDoc(doc(firestore, "users", uid), {
        role: nextRole,
        updatedAt: Date.now(),
      });
      setUsers((prev) =>
        prev.map((u) => (u.uid === uid ? { ...u, role: nextRole } : u))
      );
      setStatusMsg(`Set ${target.displayName} role to ${nextRole}.`);
    } catch (err) {
      setStatusMsg(err instanceof Error ? err.message : "Failed to update role.");
    } finally {
      setBusyUid(null);
    }
  };

  const handleToggleBan = async (uid: string) => {
    const target = users.find((u) => u.uid === uid);
    if (!target) return;
    setBusyUid(uid);
    const nextBanned = !target.banned;
    try {
      await updateDoc(doc(firestore, "users", uid), {
        banned: nextBanned,
        updatedAt: Date.now(),
      });
      setUsers((prev) =>
        prev.map((u) => (u.uid === uid ? { ...u, banned: nextBanned } : u))
      );
      setStatusMsg(
        `${nextBanned ? "Suspended" : "Restored"} ${target.displayName}.`
      );
    } catch (err) {
      setStatusMsg(err instanceof Error ? err.message : "Failed to update status.");
    } finally {
      setBusyUid(null);
    }
  };

  const handleDeleteRoom = async (roomId: string) => {
    try {
      await remove(ref(database, `duels/${roomId}`));
      setRooms((prev) => prev.filter((r) => r.id !== roomId));
      setStatusMsg(`Closed duel room ${roomId}.`);
    } catch (err) {
      setStatusMsg(err instanceof Error ? err.message : "Failed to close room.");
    }
  };

  if (authLoading) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <Loader2 className="h-7 w-7 animate-spin text-[var(--primary)]" />
      </div>
    );
  }

  if (!user) {
    return (
      <div className="mx-auto max-w-lg px-5 py-16 text-center">
        <ShieldAlert className="mx-auto h-10 w-10 text-[var(--primary)]" />
        <h1 className="mt-4 font-display text-3xl font-extrabold uppercase">
          Admin Sign In Required
        </h1>
        <p className="mt-2 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
          Sign in with an authorized administrator account to access the
          REPDUELS operations console.
        </p>
        <Link
          href="/auth"
          className="mt-6 inline-flex items-center gap-2 rounded-xl bg-[var(--primary)] px-6 py-3 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)]"
        >
          Go to Sign In
        </Link>
      </div>
    );
  }

  if (!isAdmin) {
    return (
      <div className="mx-auto max-w-xl px-5 py-16">
        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-7 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center gap-3 text-[var(--error)]">
            <ShieldAlert className="h-6 w-6" />
            <h1 className="font-display text-3xl font-extrabold uppercase">
              Access Restricted
            </h1>
          </div>
          <p className="mt-3 text-sm leading-relaxed text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/75">
            Signed in as <strong>{user.email}</strong>, which does not have
            admin privileges yet.
          </p>
          <p className="mt-3 rounded-xl bg-[var(--alabaster)] p-3.5 font-mono text-xs dark:bg-[var(--espresso)]">
            To grant access: add your email to <code>ADMIN_EMAILS</code> in{" "}
            <code>.env.local</code>, or set{" "}
            <code>role: &quot;admin&quot;</code> on{" "}
            <code>users/{user.uid}</code> in Firestore.
          </p>
          <Link
            href="/dashboard"
            className="mt-5 inline-flex rounded-xl bg-[var(--primary)] px-5 py-2.5 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)]"
          >
            Back to Dashboard
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-6 py-10">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-3xl font-semibold tracking-[-0.02em] sm:text-4xl">
            Admin operations console
          </h1>
          <p className="mt-1.5 text-sm text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
            Manage athletes, ELO standings, live RTDB duel rooms, and system
            health.
          </p>
        </div>

        <button
          type="button"
          onClick={loadAdminData}
          disabled={loadingData}
          className="inline-flex items-center gap-2 rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-4 py-2 text-sm font-medium hover:border-[var(--on-alabaster)]/30 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
        >
          <RefreshCw className={`h-4 w-4 ${loadingData ? "animate-spin" : ""}`} strokeWidth={1.6} />
          Refresh data
        </button>
      </div>

      {statusMsg && (
        <div className="mt-4 flex items-center justify-between rounded-xl border border-[var(--success)]/40 bg-[var(--success)]/10 px-4 py-2.5 text-xs font-semibold text-[var(--success)]">
          <span>{statusMsg}</span>
          <button type="button" onClick={() => setStatusMsg(null)} className="underline">
            Dismiss
          </button>
        </div>
      )}

      {/* KPI Strip */}
      <div className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between text-xs font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            <span>Athletes</span>
            <Users className="h-4 w-4 text-[var(--primary)]" />
          </div>
          <p className="mt-2 font-mono text-3xl font-extrabold tabular-nums">
            {users.length}
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between text-xs font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            <span>Verified Reps</span>
            <Activity className="h-4 w-4 text-[var(--success)]" />
          </div>
          <p className="mt-2 font-mono text-3xl font-extrabold tabular-nums">
            {totalReps.toLocaleString()}
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between text-xs font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            <span>Recent Matches</span>
            <Swords className="h-4 w-4 text-[var(--ochre)]" />
          </div>
          <p className="mt-2 font-mono text-3xl font-extrabold tabular-nums">
            {matches.length}
          </p>
        </div>

        <div className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center justify-between text-xs font-bold uppercase text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            <span>Live RTDB Rooms</span>
            <ShieldCheck className="h-4 w-4 text-[var(--primary)]" />
          </div>
          <p className="mt-2 font-mono text-3xl font-extrabold tabular-nums">
            {rooms.length}
          </p>
        </div>
      </div>

      {/* System Diagnostics */}
      {health && (
        <div className="mt-6 flex flex-wrap items-center gap-3 rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] px-5 py-3.5 text-xs dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <span className="font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            Services:
          </span>
          <span className="inline-flex items-center gap-1 font-semibold">
            <CheckCircle2
              className={`h-3.5 w-3.5 ${
                health.firebaseConfigured ? "text-[var(--success)]" : "text-[var(--error)]"
              }`}
            />
            Firestore
          </span>
          <span className="inline-flex items-center gap-1 font-semibold">
            <CheckCircle2
              className={`h-3.5 w-3.5 ${
                health.rtdbConfigured ? "text-[var(--success)]" : "text-[var(--error)]"
              }`}
            />
            Realtime DB
          </span>
          <span className="inline-flex items-center gap-1 font-semibold">
            <CheckCircle2
              className={`h-3.5 w-3.5 ${
                health.nvidiaConfigured ? "text-[var(--success)]" : "text-[var(--error)]"
              }`}
            />
            NVIDIA AI Coach
          </span>
        </div>
      )}

      {/* Athlete Management Table */}
      <section className="mt-8 rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-display text-2xl font-bold uppercase">
            Athlete Directory
          </h2>
          <div className="relative w-full sm:w-72">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[var(--stone-muted)]" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search name, email, UID..."
              className="w-full rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] py-2 pl-9 pr-3 text-xs outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
            />
          </div>
        </div>

        <div className="mt-4 overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[var(--stone-border)] text-[11px] font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:border-[var(--espresso-border)] dark:text-[var(--on-espresso)]/60">
                <th className="py-2.5 pr-4">Athlete</th>
                <th className="py-2.5 pr-4">ELO</th>
                <th className="py-2.5 pr-4">Reps</th>
                <th className="py-2.5 pr-4">W / L</th>
                <th className="py-2.5 pr-4">Role</th>
                <th className="py-2.5 text-right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredUsers.map((u) => (
                <tr
                  key={u.uid}
                  className="border-b border-[var(--stone-border)]/60 last:border-b-0 dark:border-[var(--espresso-border)]/60"
                >
                  <td className="py-3 pr-4">
                    <p className="font-bold">
                      {u.displayName}{" "}
                      {u.banned && (
                        <span className="ml-1 rounded bg-[var(--error)]/15 px-1.5 py-0.5 text-[10px] text-[var(--error)]">
                          BANNED
                        </span>
                      )}
                    </p>
                    <p className="text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      {u.email || u.uid}
                    </p>
                  </td>
                  <td className="py-3 pr-4 font-mono font-bold tabular-nums text-[var(--primary)]">
                    {u.elo ?? 1200}
                  </td>
                  <td className="py-3 pr-4 font-mono tabular-nums">
                    {(u.totalReps ?? 0).toLocaleString()}
                  </td>
                  <td className="py-3 pr-4 font-mono tabular-nums">
                    {u.wins ?? 0}/{u.losses ?? 0}
                  </td>
                  <td className="py-3 pr-4">
                    <span
                      className={`rounded-md px-2 py-0.5 text-[10px] font-bold uppercase ${
                        u.role === "admin"
                          ? "bg-[var(--primary)]/15 text-[var(--primary)]"
                          : "bg-[var(--stone-surface)] dark:bg-[var(--espresso-elevated)]"
                      }`}
                    >
                      {u.role || "user"}
                    </span>
                  </td>
                  <td className="py-3 text-right">
                    <div className="inline-flex items-center gap-1.5">
                      <button
                        type="button"
                        disabled={busyUid === u.uid}
                        onClick={() => handleAdjustElo(u.uid, 25)}
                        className="rounded-lg border border-[var(--stone-border)] px-2 py-1 font-mono text-[11px] font-bold hover:border-[var(--primary)] dark:border-[var(--espresso-border)]"
                      >
                        +25 ELO
                      </button>
                      <button
                        type="button"
                        disabled={busyUid === u.uid}
                        onClick={() => handleToggleRole(u.uid)}
                        className="rounded-lg border border-[var(--stone-border)] px-2 py-1 text-[11px] font-bold hover:border-[var(--primary)] dark:border-[var(--espresso-border)]"
                      >
                        {u.role === "admin" ? "Demote" : "Make Admin"}
                      </button>
                      <button
                        type="button"
                        disabled={busyUid === u.uid}
                        onClick={() => handleToggleBan(u.uid)}
                        className="rounded-lg border border-[var(--error)]/40 px-2 py-1 text-[11px] font-bold text-[var(--error)] hover:bg-[var(--error)]/10"
                        title={u.banned ? "Unban" : "Ban"}
                      >
                        <Ban className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Live RTDB Rooms + Solo Workouts */}
      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <h2 className="font-display text-2xl font-bold uppercase">
            Live Duel Rooms (RTDB)
          </h2>
          {rooms.length === 0 ? (
            <p className="mt-3 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
              No active duel rooms in Realtime Database.
            </p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {rooms.map((r) => (
                <div
                  key={r.id}
                  className="flex items-center justify-between rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-3.5 py-2.5 text-xs dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                >
                  <div>
                    <p className="font-mono font-bold">{r.id}</p>
                    <p className="text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      {r.mode} • {r.status} •{" "}
                      {Object.keys(r.participants || {}).length} players
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => handleDeleteRoom(r.id)}
                    className="inline-flex items-center gap-1 rounded-lg border border-[var(--error)]/40 px-2.5 py-1 text-[11px] font-bold text-[var(--error)] hover:bg-[var(--error)]/10"
                  >
                    <Trash2 className="h-3 w-3" />
                    Close
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] p-5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <h2 className="font-display text-2xl font-bold uppercase">
            Recent Solo AI Lab Sets
          </h2>
          {workouts.length === 0 ? (
            <p className="mt-3 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
              No solo workout sets logged yet.
            </p>
          ) : (
            <div className="mt-3 space-y-2.5">
              {workouts.slice(0, 8).map((w) => (
                <div
                  key={w.id}
                  className="flex items-center justify-between rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-3.5 py-2.5 text-xs dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                >
                  <div>
                    <p className="font-bold uppercase">{w.exercise}</p>
                    <p className="font-mono text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      UID: {w.uid.slice(0, 10)}…
                    </p>
                  </div>
                  <div className="text-right font-mono">
                    <p className="font-bold text-[var(--primary)]">
                      {w.reps} reps
                    </p>
                    <p className="text-[11px] text-[var(--success)]">
                      {w.avgFormScore}% form
                    </p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
