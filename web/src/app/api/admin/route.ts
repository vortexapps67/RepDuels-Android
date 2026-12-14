import { NextRequest, NextResponse } from "next/server";

function getBearerToken(req: NextRequest): string {
  const header = req.headers.get("authorization") || "";
  if (!header.toLowerCase().startsWith("bearer ")) return "";
  return header.slice(7).trim();
}

function getAllowedAdminEmails(): string[] {
  const raw = process.env.ADMIN_EMAILS || "";
  return raw
    .split(",")
    .map((e) => e.trim().toLowerCase())
    .filter(Boolean);
}

async function verifyFirebaseIdToken(idToken: string): Promise<{
  uid: string;
  email: string;
} | null> {
  const apiKey = process.env.NEXT_PUBLIC_FIREBASE_API_KEY;
  if (!apiKey || !idToken) return null;

  try {
    const res = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken }),
      }
    );
    if (!res.ok) return null;
    const data = await res.json();
    const user = data?.users?.[0];
    if (!user?.localId) return null;
    return {
      uid: String(user.localId),
      email: String(user.email || "").toLowerCase(),
    };
  } catch {
    return null;
  }
}

export async function GET(req: NextRequest) {
  const action = req.nextUrl.searchParams.get("action") || "health";

  if (action === "health") {
    return NextResponse.json({
      ok: true,
      firebaseConfigured: Boolean(
        process.env.NEXT_PUBLIC_FIREBASE_API_KEY &&
          process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID
      ),
      rtdbConfigured: Boolean(process.env.NEXT_PUBLIC_FIREBASE_DATABASE_URL),
      nvidiaConfigured: Boolean(process.env.NVIDIA_API_KEY),
      adminEmailsConfigured: getAllowedAdminEmails().length > 0,
    });
  }

  if (action === "whoami") {
    const token = getBearerToken(req);
    const verified = await verifyFirebaseIdToken(token);
    if (!verified) {
      return NextResponse.json({ isAdmin: false, email: null });
    }
    const allowed = getAllowedAdminEmails();
    const isAdmin =
      allowed.length > 0 && allowed.includes(verified.email.toLowerCase());
    return NextResponse.json({
      isAdmin,
      uid: verified.uid,
      email: verified.email,
    });
  }

  return NextResponse.json({ error: "Unknown action" }, { status: 400 });
}
