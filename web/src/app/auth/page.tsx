"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import {
  createUserWithEmailAndPassword,
  GoogleAuthProvider,
  signInWithEmailAndPassword,
  signInWithPopup,
  updateProfile,
} from "firebase/auth";
import { doc, getDoc, setDoc } from "firebase/firestore";
import { getDownloadURL, ref, uploadBytes } from "firebase/storage";
import { ArrowLeft, Camera, Loader2, Shield, Swords, Upload } from "lucide-react";
import { auth, firestore, storage } from "@/lib/firebase";
import type { UserProfile } from "@/lib/types";

const COUNTRIES = [
  "United States",
  "United Kingdom",
  "Canada",
  "India",
  "Japan",
  "Germany",
  "Brazil",
  "Australia",
  "France",
  "South Korea",
];

export default function AuthPage() {
  const router = useRouter();
  const [mode, setMode] = useState<"login" | "signup">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [username, setUsername] = useState("");
  const [country, setCountry] = useState("United States");
  const [avatarFile, setAvatarFile] = useState<File | null>(null);
  const [avatarPreview, setAvatarPreview] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleAvatarChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setAvatarFile(file);
    setAvatarPreview(URL.createObjectURL(file));
  };

  const ensureUserProfile = async (
    uid: string,
    displayName: string,
    userEmail?: string | null,
    photoURL?: string | null
  ) => {
    const userRef = doc(firestore, "users", uid);
    const snap = await getDoc(userRef);

    let uploadedPhotoURL = photoURL || "";
    if (avatarFile) {
      const storageRef = ref(storage, `avatars/${uid}/${Date.now()}_${avatarFile.name}`);
      await uploadBytes(storageRef, avatarFile);
      uploadedPhotoURL = await getDownloadURL(storageRef);
    }

    if (!snap.exists()) {
      const now = Date.now();
      const newProfile: UserProfile & { country?: string } = {
        uid,
        displayName: displayName || "Athlete",
        email: userEmail || "",
        photoURL: uploadedPhotoURL,
        country,
        elo: 1200,
        wins: 0,
        losses: 0,
        draws: 0,
        totalReps: 0,
        streak: 0,
        bestStreak: 0,
        rankTitle: "Bronze Challenger",
        createdAt: now,
        updatedAt: now,
      };
      await setDoc(userRef, newProfile);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);

    try {
      if (mode === "signup") {
        if (!username.trim()) {
          throw new Error("Please enter an athlete username.");
        }
        const cred = await createUserWithEmailAndPassword(auth, email, password);
        await updateProfile(cred.user, { displayName: username.trim() });
        await ensureUserProfile(
          cred.user.uid,
          username.trim(),
          cred.user.email,
          cred.user.photoURL
        );
      } else {
        const cred = await signInWithEmailAndPassword(auth, email, password);
        await ensureUserProfile(
          cred.user.uid,
          cred.user.displayName || "Athlete",
          cred.user.email,
          cred.user.photoURL
        );
      }
      router.push("/dashboard");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Authentication failed.");
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleSignIn = async () => {
    setError(null);
    setLoading(true);
    try {
      const provider = new GoogleAuthProvider();
      const cred = await signInWithPopup(auth, provider);
      await ensureUserProfile(
        cred.user.uid,
        cred.user.displayName || "Athlete",
        cred.user.email,
        cred.user.photoURL
      );
      router.push("/dashboard");
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : "Google sign-in failed.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[var(--alabaster)] px-6 py-10 text-[var(--on-alabaster)] dark:bg-[var(--espresso)] dark:text-[var(--on-espresso)]">
      <div className="mx-auto max-w-md">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] hover:text-[var(--on-alabaster)] dark:text-[var(--on-espresso)]/70 dark:hover:text-[var(--on-espresso)]"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to Gallery
        </Link>

        <div className="mt-6 rounded-3xl border border-[var(--stone-border)] bg-[var(--travertine)] p-8 shadow-xl dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-full bg-[var(--primary)] text-[var(--on-primary)]">
              <Swords className="h-4 w-4" />
            </span>
            <div>
              <h1 className="font-serif text-2xl font-bold">
                {mode === "login" ? "Athlete Sign In" : "Create Athlete Profile"}
              </h1>
              <p className="text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                Enter the REPDUELS global arena
              </p>
            </div>
          </div>

          {/* Mode Toggle */}
          <div className="mt-6 grid grid-cols-2 rounded-full border border-[var(--stone-border)] bg-[var(--alabaster)] p-1 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
            <button
              type="button"
              onClick={() => setMode("login")}
              className={`rounded-full py-2 text-xs font-bold uppercase tracking-wider transition-colors ${
                mode === "login"
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70"
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => setMode("signup")}
              className={`rounded-full py-2 text-xs font-bold uppercase tracking-wider transition-colors ${
                mode === "signup"
                  ? "bg-[var(--primary)] text-[var(--on-primary)]"
                  : "text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70"
              }`}
            >
              Sign Up
            </button>
          </div>

          {error && (
            <div className="mt-4 rounded-xl border border-[var(--error)]/30 bg-[var(--error)]/10 px-4 py-3 text-xs font-medium text-[var(--error)]">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            {mode === "signup" && (
              <>
                <div className="flex items-center gap-4">
                  <label className="relative flex h-16 w-16 cursor-pointer items-center justify-center overflow-hidden rounded-full border border-dashed border-[var(--stone-border)] bg-[var(--alabaster)] hover:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
                    {avatarPreview ? (
                      // eslint-disable-next-line @next/next/no-img-element
                      <img
                        src={avatarPreview}
                        alt="Avatar preview"
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <Camera className="h-5 w-5 text-[var(--stone-muted)]" />
                    )}
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handleAvatarChange}
                      className="hidden"
                    />
                  </label>
                  <div className="text-xs">
                    <p className="font-bold">Athlete Avatar</p>
                    <p className="text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                      <Upload className="mr-1 inline h-3 w-3" />
                      Optional • Uploaded to Firebase Storage
                    </p>
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                    Username
                  </label>
                  <input
                    type="text"
                    required
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    placeholder="e.g. IronVance"
                    className="mt-1.5 w-full rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-2.5 text-sm outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                    Country
                  </label>
                  <select
                    value={country}
                    onChange={(e) => setCountry(e.target.value)}
                    className="mt-1.5 w-full rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-2.5 text-sm outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                  >
                    {COUNTRIES.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
              </>
            )}

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                Email
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="athlete@repduels.com"
                className="mt-1.5 w-full rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-2.5 text-sm outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
              />
            </div>

            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/70">
                Password
              </label>
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="mt-1.5 w-full rounded-xl border border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-2.5 text-sm outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="flex w-full items-center justify-center gap-2 rounded-full bg-[var(--primary)] py-3 text-xs font-bold uppercase tracking-wider text-[var(--on-primary)] transition-colors hover:bg-[var(--primary-pressed)] disabled:opacity-60"
            >
              {loading && <Loader2 className="h-4 w-4 animate-spin" />}
              {mode === "login" ? "Sign In" : "Create Account"}
            </button>
          </form>

          <div className="my-5 flex items-center gap-3">
            <div className="h-px flex-1 bg-[var(--stone-border)] dark:bg-[var(--espresso-border)]" />
            <span className="text-[10px] font-bold uppercase tracking-widest text-[var(--stone-muted)]">
              OR
            </span>
            <div className="h-px flex-1 bg-[var(--stone-border)] dark:bg-[var(--espresso-border)]" />
          </div>

          <button
            type="button"
            onClick={handleGoogleSignIn}
            disabled={loading}
            className="flex w-full items-center justify-center gap-2 rounded-full border border-[var(--stone-border)] bg-[var(--alabaster)] py-3 text-xs font-bold uppercase tracking-wider transition-colors hover:bg-[var(--travertine)] disabled:opacity-60 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)] dark:hover:bg-[var(--espresso-border)]"
          >
            Continue with Google
          </button>

          <p className="mt-5 flex items-center justify-center gap-1.5 text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
            <Shield className="h-3.5 w-3.5 text-[var(--success)]" />
            On-device AI pose estimation. Camera never leaves your browser.
          </p>
        </div>
      </div>
    </div>
  );
}
