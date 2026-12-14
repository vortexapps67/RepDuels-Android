import { NextRequest, NextResponse } from "next/server";

const NVIDIA_API_URL = "https://integrate.api.nvidia.com/v1/chat/completions";

interface ChatMessage {
  role: "user" | "assistant";
  content: string;
}

interface ChatRequest {
  message?: string;
  history?: ChatMessage[];
  userContext?: {
    displayName?: string;
    elo?: number;
    totalReps?: number;
    wins?: number;
    losses?: number;
  };
}

export async function POST(req: NextRequest) {
  const apiKey = process.env.NVIDIA_API_KEY;
  if (!apiKey) {
    return NextResponse.json(
      { error: "NVIDIA_API_KEY is not configured on the server." },
      { status: 500 }
    );
  }

  let body: ChatRequest;
  try {
    body = (await req.json()) as ChatRequest;
  } catch {
    return NextResponse.json({ error: "Invalid JSON body." }, { status: 400 });
  }

  const message = String(body.message ?? "").trim();
  if (!message) {
    return NextResponse.json({ error: "Message is required." }, { status: 400 });
  }

  const ctx = body.userContext;
  const athleteSummary = ctx?.displayName
    ? `Current athlete: ${ctx.displayName}, ELO ${ctx.elo ?? 1200}, ${ctx.totalReps ?? 0} total reps, ${ctx.wins ?? 0}W/${ctx.losses ?? 0}L.`
    : "Athlete is currently browsing as a guest.";

  const systemPrompt =
    "You are REPDUELS AI Coach — a crisp, motivating bodyweight strength and calisthenics coach. " +
    "You help athletes improve pushup form (elbow angle <= 90-100 deg at bottom, straight plank line >= 145 deg, full lockout >= 155 deg), " +
    "build rep endurance, prepare for 1v1 ELO duels (Ranked 60s, Casual 60s, Blitz 30s), and troubleshoot camera framing. " +
    "Keep answers concise (under 110 words), practical, and structured. " +
    athleteSummary;

  const history = Array.isArray(body.history)
    ? body.history
        .slice(-6)
        .filter((m) => m.role === "user" || m.role === "assistant")
        .map((m) => ({ role: m.role, content: String(m.content).slice(0, 600) }))
    : [];

  try {
    const res = await fetch(NVIDIA_API_URL, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${apiKey}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        model: "nvidia/nemotron-3.5-lightning-30b-a3b",
        messages: [
          { role: "system", content: systemPrompt },
          ...history,
          { role: "user", content: message.slice(0, 700) },
        ],
        temperature: 0.45,
        max_tokens: 240,
        chat_template_kwargs: { enable_thinking: false },
      }),
    });

    if (!res.ok) {
      const errText = await res.text();
      return NextResponse.json(
        { error: `AI service error (${res.status}): ${errText.slice(0, 180)}` },
        { status: res.status }
      );
    }

    const data = await res.json();
    const reply =
      data?.choices?.[0]?.message?.content?.trim() ||
      "Keep your core braced, lower to 90° elbow flexion, and press explosively!";

    return NextResponse.json({ reply });
  } catch (err) {
    return NextResponse.json(
      {
        error:
          err instanceof Error ? err.message : "Failed to reach AI Coach API.",
      },
      { status: 502 }
    );
  }
}
