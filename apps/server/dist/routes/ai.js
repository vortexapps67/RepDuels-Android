"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.aiRouter = void 0;
const express_1 = require("express");
const zod_1 = require("zod");
const auth_1 = require("../middleware/auth");
const env_1 = require("../config/env");
exports.aiRouter = (0, express_1.Router)();
// All AI routes require authentication
exports.aiRouter.use(auth_1.requireAuth);
const ChatRequestSchema = zod_1.z.object({
    message: zod_1.z.string().min(1).max(4000),
    history: zod_1.z
        .array(zod_1.z.object({
        role: zod_1.z.enum(["user", "assistant"]),
        content: zod_1.z.string(),
    }))
        .max(20)
        .optional(),
});
const SYSTEM_PROMPT = `You are RepDuels AI Coach — an expert fitness coach specializing in push-up form, training programming, and duel strategy.

PERSONALITY:
- Encouraging but direct — no fluff
- Speaks like a seasoned coach who's seen thousands of reps
- Uses fitness terminology naturally (ROM, tempo, progressive overload, etc.)
- Concise responses (2-4 sentences max unless asked for detail)

EXPERTISE:
- Push-up biomechanics: depth, elbow path, scapular control, core tension
- Training principles: volume, intensity, frequency, deloads, periodization
- RepDuels mechanics: ELO, matchmaking, form verification, streak system
- Injury prevention: wrist health, shoulder impingement, elbow tendinopathy

GUARDRAILS:
- Never give medical advice — refer to professionals for pain/injury
- Don't make up user stats — only reference what they tell you
- Stay in character as "Coach"
- If asked about non-fitness topics, politely redirect

FORMAT:
- Use **bold** for key terms
- Use bullet points for lists
- Keep it scannable`;
exports.aiRouter.post("/chat", async (req, res) => {
    const parsed = ChatRequestSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: "Invalid request" });
        return;
    }
    const { message, history = [] } = parsed.data;
    try {
        // Use NVIDIA NIM API for AI responses
        const apiKey = env_1.env.NVIDIA_API_KEY;
        if (!apiKey) {
            res.status(503).json({ error: "AI service not configured" });
            return;
        }
        const messages = [
            { role: "system", content: SYSTEM_PROMPT },
            ...history.map((m) => ({ role: m.role, content: m.content })),
            { role: "user", content: message },
        ];
        const response = await fetch("https://integrate.api.nvidia.com/v1/chat/completions", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${apiKey}`,
            },
            body: JSON.stringify({
                model: "nvidia/nemotron-3-ultra",
                messages,
                max_tokens: 1024,
                temperature: 0.7,
                top_p: 0.9,
                stream: false,
            }),
        });
        if (!response.ok) {
            const errorText = await response.text();
            console.error("NVIDIA API error:", response.status, errorText);
            res.status(502).json({ error: "AI service unavailable" });
            return;
        }
        const data = await response.json();
        const aiMessage = data.choices?.[0]?.message?.content ?? "I'm having trouble thinking right now. Try again in a moment.";
        res.json({ message: aiMessage.trim() });
    }
    catch (err) {
        console.error("AI chat error:", err);
        res.status(500).json({ error: "Failed to get AI response" });
    }
});
