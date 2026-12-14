import { NextRequest, NextResponse } from "next/server";

const NVIDIA_API_URL = "https://integrate.api.nvidia.com/v1/chat/completions";

interface CoachRequest {
  exercise?: string;
  reps?: number;
  opponentReps?: number;
  formScore?: number;
  durationSec?: number;
  outcome?: "win" | "loss" | "draw";
  imageBase64?: string;
}

export async function POST(req: NextRequest) {
  const apiKey = process.env.NVIDIA_API_KEY;
  if (!apiKey) {
    return NextResponse.json(
      { error: "NVIDIA_API_KEY is not configured on the server." },
      { status: 500 }
    );
  }

  let body: CoachRequest;
  try {
    body = (await req.json()) as CoachRequest;
  } catch {
    return NextResponse.json({ error: "Invalid JSON body." }, { status: 400 });
  }

  const exercise = body.exercise ?? "Push-Up";
  const reps = typeof body.reps === "number" ? body.reps : 0;
  const opponentReps = typeof body.opponentReps === "number" ? body.opponentReps : 0;
  const formScore = typeof body.formScore === "number" ? body.formScore : 0;
  const durationSec = typeof body.durationSec === "number" ? body.durationSec : 60;
  const outcome = body.outcome ?? "draw";

  const hasImage = typeof body.imageBase64 === "string" && body.imageBase64.startsWith("data:image/");
  const model = hasImage
    ? "nvidia/nemotron-3.5-super-vl-120b-a12b"
    : "nvidia/nemotron-3.5-lightning-30b-a3b";

  const systemPrompt =
    "You are REPDUEL's concise athletic form & exercise coach. " +
    "Respond in JSON with keys: exerciseRecognized (string), formVerdict (string, max 12 words), and coachingTips (array of 2 short actionable strings, max 16 words each).";

  const userText =
    `Exercise: ${exercise}. Match outcome: ${outcome}. ` +
    `Reps completed: ${reps} vs opponent ${opponentReps} in ${durationSec}s. ` +
    `AI pose form score: ${formScore}%. ` +
    `Evaluate exercise form, depth/alignment consistency, and pacing.`;

  const messages = hasImage
    ? [
        { role: "system", content: systemPrompt },
        {
          role: "user",
          content: [
            { type: "text", text: userText },
            { type: "image_url", image_url: { url: body.imageBase64 } },
          ],
        },
      ]
    : [
        { role: "system", content: systemPrompt },
        { role: "user", content: userText },
      ];

  try {
    const res = await fetch(NVIDIA_API_URL, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${apiKey}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        model,
        messages,
        temperature: 0.3,
        max_tokens: 220,
        chat_template_kwargs: { enable_thinking: false },
      }),
    });

    if (!res.ok) {
      const errText = await res.text();
      return NextResponse.json(
        { error: `NVIDIA API error (${res.status}): ${errText}` },
        { status: res.status }
      );
    }

    const data = await res.json();
    const rawContent: string = data?.choices?.[0]?.message?.content ?? "";

    // Parse JSON if model returned JSON, otherwise wrap cleanly
    const jsonMatch = rawContent.match(/\{[\s\S]*\}/);
    if (jsonMatch) {
      try {
        const parsed = JSON.parse(jsonMatch[0]);
        return NextResponse.json({
          exerciseRecognized: parsed.exerciseRecognized ?? exercise,
          formVerdict: parsed.formVerdict ?? "Solid effort — keep core braced.",
          coachingTips: Array.isArray(parsed.coachingTips)
            ? parsed.coachingTips.slice(0, 3)
            : ["Maintain a straight plank line from shoulders to ankles."],
          model,
        });
      } catch {
        // fall through to text fallback
      }
    }

    return NextResponse.json({
      exerciseRecognized: exercise,
      formVerdict: rawContent.slice(0, 120) || "Form analysis complete.",
      coachingTips: [
        "Lower until elbows reach ~90 degrees before pressing up.",
        "Keep hips aligned with shoulders throughout each rep.",
      ],
      model,
    });
  } catch (err) {
    return NextResponse.json(
      { error: err instanceof Error ? err.message : "Failed to reach NVIDIA API." },
      { status: 502 }
    );
  }
}
