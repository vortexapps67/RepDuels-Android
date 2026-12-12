"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { signOut } from "firebase/auth";
import {
  Bell,
  Camera,
  CheckCircle2,
  LogOut,
  Palette,
  ShieldCheck,
  Volume2,
  XCircle,
} from "lucide-react";
import { auth } from "@/lib/firebase";

export default function SettingsPage() {
  const router = useRouter();
  const [cameraStatus, setCameraStatus] = useState<"unknown" | "granted" | "denied">("unknown");
  const [soundEnabled, setSoundEnabled] = useState(true);
  const [notificationsEnabled, setNotificationsEnabled] = useState(true);
  const [themePref, setThemePref] = useState<"system" | "light" | "dark">("system");

  useEffect(() => {
    const savedSound = localStorage.getItem("repduels_sound");
    const savedNotif = localStorage.getItem("repduels_notifications");
    const savedTheme = localStorage.getItem("repduels_theme") as
      | "system"
      | "light"
      | "dark"
      | null;

    if (savedSound !== null) setSoundEnabled(savedSound === "true");
    if (savedNotif !== null) setNotificationsEnabled(savedNotif === "true");
    if (savedTheme) setThemePref(savedTheme);
  }, []);

  const checkCameraPermission = async () => {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: true });
      stream.getTracks().forEach((t) => t.stop());
      setCameraStatus("granted");
    } catch {
      setCameraStatus("denied");
    }
  };

  const toggleSound = () => {
    const next = !soundEnabled;
    setSoundEnabled(next);
    localStorage.setItem("repduels_sound", String(next));
  };

  const toggleNotifications = () => {
    const next = !notificationsEnabled;
    setNotificationsEnabled(next);
    localStorage.setItem("repduels_notifications", String(next));
  };

  const handleThemeChange = (next: "system" | "light" | "dark") => {
    setThemePref(next);
    localStorage.setItem("repduels_theme", next);
  };

  const handleSignOut = async () => {
    await signOut(auth);
    router.push("/");
  };

  return (
    <div className="mx-auto max-w-3xl px-6 py-10">
      <p className="text-xs font-bold uppercase tracking-widest text-[var(--primary)]">
        Preferences &amp; Diagnostics
      </p>
      <h1 className="mt-1 font-serif text-4xl font-bold">Settings</h1>

      <div className="mt-8 space-y-6">
        {/* Camera Permissions */}
        <section className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <Camera className="h-5 w-5 text-[var(--primary)]" />
              <div>
                <h2 className="font-serif text-xl font-bold">Camera Permissions</h2>
                <p className="text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                  Required for real-time AI pose verification during duels.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={checkCameraPermission}
              className="rounded-full bg-[var(--primary)] px-5 py-2 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] hover:bg-[var(--primary-pressed)]"
            >
              Test Camera
            </button>
          </div>

          {cameraStatus !== "unknown" && (
            <div className="mt-4 flex items-center gap-2 text-xs font-bold">
              {cameraStatus === "granted" ? (
                <span className="inline-flex items-center gap-1.5 text-[var(--success)]">
                  <CheckCircle2 className="h-4 w-4" />
                  Camera access granted and ready.
                </span>
              ) : (
                <span className="inline-flex items-center gap-1.5 text-[var(--error)]">
                  <XCircle className="h-4 w-4" />
                  Camera access denied. Enable camera permissions in your browser settings.
                </span>
              )}
            </div>
          )}
        </section>

        {/* Privacy Explanation */}
        <section className="rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-start gap-3">
            <ShieldCheck className="mt-0.5 h-5 w-5 text-[var(--success)]" />
            <div>
              <h2 className="font-serif text-xl font-bold">On-Device Privacy</h2>
              <p className="mt-1 text-sm leading-relaxed text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                REPDUELS runs MediaPipe pose estimation 100% locally in your browser.
                Raw video frames are never recorded, uploaded, or stored on our servers—only
                verified rep counts and form scores are synced during matches.
              </p>
            </div>
          </div>
        </section>

        {/* Audio, Notifications & Theme */}
        <section className="space-y-4 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <h2 className="font-serif text-xl font-bold">Arena Preferences</h2>

          <div className="flex items-center justify-between border-b border-[var(--stone-border)] pb-4 dark:border-[var(--espresso-border)]">
            <div className="flex items-center gap-3">
              <Volume2 className="h-4 w-4 text-[var(--primary)]" />
              <span className="text-sm font-bold">Rep &amp; Countdown Audio Cues</span>
            </div>
            <button
              type="button"
              onClick={toggleSound}
              className={`rounded-full px-4 py-1.5 text-xs font-bold uppercase ${
                soundEnabled
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "bg-[var(--alabaster)] text-[var(--stone-muted)] dark:bg-[var(--espresso)]"
              }`}
            >
              {soundEnabled ? "On" : "Off"}
            </button>
          </div>

          <div className="flex items-center justify-between border-b border-[var(--stone-border)] pb-4 dark:border-[var(--espresso-border)]">
            <div className="flex items-center gap-3">
              <Bell className="h-4 w-4 text-[var(--primary)]" />
              <span className="text-sm font-bold">Match &amp; Rank Notifications</span>
            </div>
            <button
              type="button"
              onClick={toggleNotifications}
              className={`rounded-full px-4 py-1.5 text-xs font-bold uppercase ${
                notificationsEnabled
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "bg-[var(--alabaster)] text-[var(--stone-muted)] dark:bg-[var(--espresso)]"
              }`}
            >
              {notificationsEnabled ? "On" : "Off"}
            </button>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <Palette className="h-4 w-4 text-[var(--primary)]" />
              <span className="text-sm font-bold">Theme Preference</span>
            </div>
            <div className="flex gap-1.5">
              {(["system", "light", "dark"] as const).map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => handleThemeChange(t)}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-bold uppercase ${
                    themePref === t
                      ? "bg-[var(--primary)] text-[var(--on-primary)]"
                      : "bg-[var(--alabaster)] text-[var(--stone-muted)] dark:bg-[var(--espresso)]"
                  }`}
                >
                  {t}
                </button>
              ))}
            </div>
          </div>
        </section>

        {/* Account Actions */}
        <section className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-6 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <Link
            href="/auth"
            className="text-xs font-bold uppercase tracking-wider text-[var(--primary)] hover:underline"
          >
            Switch Account / Sign In
          </Link>
          <button
            type="button"
            onClick={handleSignOut}
            className="inline-flex items-center gap-2 rounded-full border border-[var(--error)]/40 px-5 py-2 text-xs font-bold uppercase tracking-wider text-[var(--error)] hover:bg-[var(--error)]/10"
          >
            <LogOut className="h-4 w-4" />
            Sign Out
          </button>
        </section>
      </div>
    </div>
  );
}
