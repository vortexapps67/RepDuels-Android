"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
  type ReactNode,
} from "react";
import { onAuthStateChanged, signOut as firebaseSignOut, type User } from "firebase/auth";
import { doc, onSnapshot, setDoc } from "firebase/firestore";
import { auth, firestore } from "@/lib/firebase";
import type { UserProfile } from "@/lib/types";

interface AuthContextValue {
  user: User | null;
  profile: UserProfile | null;
  loading: boolean;
  isAdmin: boolean;
  refreshToken: () => Promise<string | null>;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue>({
  user: null,
  profile: null,
  loading: true,
  isAdmin: false,
  refreshToken: async () => null,
  signOut: async () => {},
});

export function getRankTitle(elo: number): string {
  if (elo >= 2200) return "Grandmaster";
  if (elo >= 1900) return "Diamond Vanguard";
  if (elo >= 1650) return "Platinum Striker";
  if (elo >= 1400) return "Gold Contender";
  if (elo >= 1200) return "Silver Challenger";
  return "Bronze Challenger";
}

function buildFallbackProfile(user: User): UserProfile {
  const now = Date.now();
  return {
    uid: user.uid,
    displayName: user.displayName || user.email?.split("@")[0] || "Athlete",
    email: user.email || "",
    photoURL: user.photoURL || "",
    country: "Global",
    role: "user",
    elo: 1200,
    wins: 0,
    losses: 0,
    draws: 0,
    totalReps: 0,
    streak: 0,
    bestStreak: 0,
    rankTitle: "Silver Challenger",
    createdAt: now,
    updatedAt: now,
  };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [isAdminByServer, setIsAdminByServer] = useState(false);

  useEffect(() => {
    let mounted = true;
    let profileUnsub: (() => void) | null = null;

    const authTimeout = setTimeout(() => {
      if (mounted) setLoading(false);
    }, 3500);

    const authUnsub = onAuthStateChanged(auth, async (firebaseUser) => {
      if (!mounted) return;
      clearTimeout(authTimeout);

      if (profileUnsub) {
        profileUnsub();
        profileUnsub = null;
      }

      setUser(firebaseUser);

      if (!firebaseUser) {
        setProfile(null);
        setIsAdminByServer(false);
        setLoading(false);
        return;
      }

      // Hydrate immediately from sessionStorage for instant UI rendering
      try {
        const cached = sessionStorage.getItem(`repduels_profile_${firebaseUser.uid}`);
        if (cached) {
          setProfile(JSON.parse(cached) as UserProfile);
          setLoading(false);
        }
      } catch {
        // Ignore storage errors
      }

      // Check server admin status in background
      firebaseUser
        .getIdToken()
        .then((token) =>
          fetch("/api/admin?action=whoami", {
            headers: { Authorization: `Bearer ${token}` },
          })
        )
        .then((res) => (res.ok ? res.json() : null))
        .then((data) => {
          if (mounted && data?.isAdmin) {
            setIsAdminByServer(true);
          }
        })
        .catch(() => {});

      const userRef = doc(firestore, "users", firebaseUser.uid);
      profileUnsub = onSnapshot(
        userRef,
        async (snap) => {
          if (!mounted) return;
          if (snap.exists()) {
            const data = snap.data() as UserProfile;
            setProfile(data);
            try {
              sessionStorage.setItem(
                `repduels_profile_${firebaseUser.uid}`,
                JSON.stringify(data)
              );
            } catch {}
          } else {
            const fallback = buildFallbackProfile(firebaseUser);
            setProfile(fallback);
            try {
              await setDoc(userRef, fallback, { merge: true });
            } catch {
              // Ignore if Firestore rules block or offline
            }
          }
          setLoading(false);
        },
        () => {
          if (!mounted) return;
          setProfile(buildFallbackProfile(firebaseUser));
          setLoading(false);
        }
      );
    });

    return () => {
      mounted = false;
      clearTimeout(authTimeout);
      authUnsub();
      if (profileUnsub) profileUnsub();
    };
  }, []);

  const refreshToken = useCallback(async () => {
    if (!auth.currentUser) return null;
    return auth.currentUser.getIdToken(true);
  }, []);

  const signOut = useCallback(async () => {
    await firebaseSignOut(auth);
  }, []);

  const isAdmin = isAdminByServer || profile?.role === "admin";

  return (
    <AuthContext.Provider
      value={{ user, profile, loading, isAdmin, refreshToken, signOut }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
