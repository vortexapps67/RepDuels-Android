"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.usersRouter = void 0;
const express_1 = require("express");
const shared_1 = require("@repduel/shared");
const prisma_1 = require("../lib/prisma");
const auth_1 = require("../middleware/auth");
exports.usersRouter = (0, express_1.Router)();
exports.usersRouter.put("/profile", auth_1.requireAuth, async (req, res) => {
    const parsed = shared_1.UpdateProfileSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: parsed.error.issues[0]?.message ?? "Invalid profile data" });
        return;
    }
    try {
        if (parsed.data.username) {
            const existing = await prisma_1.prisma.userProfile.findFirst({
                where: {
                    username: parsed.data.username,
                    NOT: { userId: req.userId },
                },
            });
            if (existing) {
                res.status(409).json({ error: "Username is already taken" });
                return;
            }
        }
        const updated = await prisma_1.prisma.userProfile.update({
            where: { userId: req.userId },
            data: parsed.data,
        });
        res.json({ profile: updated });
    }
    catch (err) {
        console.error("Update profile error:", err);
        res.status(500).json({ error: "Failed to update profile" });
    }
});
exports.usersRouter.put("/settings", auth_1.requireAuth, async (req, res) => {
    const parsed = shared_1.UpdateSettingsSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: parsed.error.issues[0]?.message ?? "Invalid settings data" });
        return;
    }
    try {
        const settings = await prisma_1.prisma.userSettings.upsert({
            where: { userId: req.userId },
            update: parsed.data,
            create: {
                userId: req.userId,
                ...parsed.data,
            },
        });
        res.json({ settings });
    }
    catch (err) {
        console.error("Update settings error:", err);
        res.status(500).json({ error: "Failed to update settings" });
    }
});
exports.usersRouter.get("/notifications", auth_1.requireAuth, async (req, res) => {
    try {
        const notifications = await prisma_1.prisma.notification.findMany({
            where: { userId: req.userId },
            orderBy: { createdAt: "desc" },
            take: 25,
        });
        res.json({ notifications });
    }
    catch (err) {
        console.error("Notifications error:", err);
        res.status(500).json({ error: "Failed to load notifications" });
    }
});
exports.usersRouter.post("/notifications/read", auth_1.requireAuth, async (req, res) => {
    try {
        await prisma_1.prisma.notification.updateMany({
            where: { userId: req.userId, read: false },
            data: { read: true },
        });
        res.json({ ok: true });
    }
    catch (err) {
        console.error("Mark notifications read error:", err);
        res.status(500).json({ error: "Failed to update notifications" });
    }
});
exports.usersRouter.post("/block", auth_1.requireAuth, async (req, res) => {
    const { blockedUserId } = req.body;
    if (!blockedUserId || blockedUserId === req.userId) {
        res.status(400).json({ error: "Invalid user to block" });
        return;
    }
    try {
        await prisma_1.prisma.userBlock.upsert({
            where: {
                blockerId_blockedId: {
                    blockerId: req.userId,
                    blockedId: blockedUserId,
                },
            },
            update: {},
            create: {
                blockerId: req.userId,
                blockedId: blockedUserId,
            },
        });
        res.json({ ok: true });
    }
    catch (err) {
        console.error("Block user error:", err);
        res.status(500).json({ error: "Failed to block user" });
    }
});
exports.usersRouter.post("/report", auth_1.requireAuth, async (req, res) => {
    const parsed = shared_1.ReportUserSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: parsed.error.issues[0]?.message ?? "Invalid report" });
        return;
    }
    try {
        const report = await prisma_1.prisma.userReport.create({
            data: {
                reporterId: req.userId,
                reportedUserId: parsed.data.reportedUserId,
                matchId: parsed.data.matchId,
                reason: parsed.data.reason,
                details: parsed.data.details,
            },
        });
        res.status(201).json({ reportId: report.id });
    }
    catch (err) {
        console.error("Report user error:", err);
        res.status(500).json({ error: "Failed to submit report" });
    }
});
// Current signed-in user's profile (used by admin check, settings, nav ELO)
const ADMIN_EMAIL = "akshanshsinha890@gmail.com";
exports.usersRouter.get("/profile", auth_1.requireAuth, async (req, res) => {
    try {
        const user = await prisma_1.prisma.user.findUnique({
            where: { id: req.userId },
            include: { profile: true, settings: true },
        });
        if (!user) {
            res.status(404).json({ error: "User not found" });
            return;
        }
        const is_admin = user.email.toLowerCase() === ADMIN_EMAIL;
        res.json({
            user: {
                id: user.id,
                email: user.email,
                provider: user.provider,
                createdAt: user.createdAt,
            },
            profile: { ...user.profile, is_admin },
            settings: user.settings,
        });
    }
    catch (err) {
        console.error("Get profile error:", err);
        res.status(500).json({ error: "Failed to load profile" });
    }
});
exports.usersRouter.get("/:username", async (req, res) => {
    try {
        const profile = await prisma_1.prisma.userProfile.findUnique({
            where: { username: req.params.username },
            include: {
                user: {
                    select: {
                        id: true,
                        createdAt: true,
                        achievements: {
                            include: { achievement: true },
                            orderBy: { unlockedAt: "desc" },
                        },
                        matchParticipations: {
                            take: 15,
                            orderBy: { joinedAt: "desc" },
                            include: {
                                match: {
                                    include: {
                                        result: true,
                                        participants: {
                                            include: {
                                                user: {
                                                    select: {
                                                        profile: {
                                                            select: { username: true, country: true, avatarUrl: true },
                                                        },
                                                    },
                                                },
                                            },
                                        },
                                    },
                                },
                            },
                        },
                    },
                },
            },
        });
        if (!profile) {
            res.status(404).json({ error: "Player not found" });
            return;
        }
        res.json({ profile });
    }
    catch (err) {
        console.error("Get user profile error:", err);
        res.status(500).json({ error: "Failed to load player profile" });
    }
});
