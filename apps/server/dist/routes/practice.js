"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.practiceRouter = void 0;
const express_1 = require("express");
const prisma_1 = require("../lib/prisma");
const auth_1 = require("../middleware/auth");
exports.practiceRouter = (0, express_1.Router)();
// POST /api/practice/sessions — save a solo practice session (best-effort)
// Body: { pushupType, reps, durationSeconds }
exports.practiceRouter.post("/sessions", auth_1.requireAuth, async (req, res) => {
    try {
        const { pushupType = "NORMAL", reps = 0, durationSeconds = 0 } = req.body || {};
        if (!pushupType || typeof reps !== "number" || typeof durationSeconds !== "number") {
            res.status(400).json({ error: "pushupType, reps and durationSeconds are required" });
            return;
        }
        const session = await prisma_1.prisma.practiceSession.create({
            data: {
                userId: req.userId,
                pushupType: String(pushupType).toUpperCase().slice(0, 32),
                reps: Math.max(0, Math.floor(reps)),
                durationSeconds: Math.max(0, Math.floor(durationSeconds)),
            },
        });
        res.json({ ok: true, session });
    }
    catch (err) {
        console.error("Save practice session error:", err);
        res.status(500).json({ error: "Failed to save practice session" });
    }
});
// GET /api/practice/sessions?userId=... — list a user's sessions
exports.practiceRouter.get("/sessions", async (req, res) => {
    const requestedUserId = String(req.query.userId ?? "");
    // If authenticated with own token but no userId param, default to self.
    const selfId = req.userId;
    let resolvedUserId = requestedUserId || (selfId ? selfId : undefined);
    if (!resolvedUserId) {
        res.status(400).json({ error: "userId is required" });
        return;
    }
    try {
        const sessions = await prisma_1.prisma.practiceSession.findMany({
            where: { userId: resolvedUserId },
            orderBy: { createdAt: "desc" },
            take: 50,
        });
        res.json({ sessions });
    }
    catch (err) {
        console.error("Load practice sessions error:", err);
        res.status(500).json({ error: "Failed to load practice sessions" });
    }
});
