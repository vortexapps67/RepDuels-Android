"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.adminRouter = void 0;
const express_1 = require("express");
const prisma_1 = require("../lib/prisma");
const auth_1 = require("../middleware/auth");
exports.adminRouter = (0, express_1.Router)();
// All admin routes require admin access
exports.adminRouter.use(auth_1.requireAuth, auth_1.requireAdmin);
// Helper to get query param as string
function getQueryString(req, key, defaultValue = "") {
    const val = req.query[key];
    if (val === undefined)
        return defaultValue;
    if (Array.isArray(val))
        return val[0] ?? defaultValue;
    return val ?? defaultValue;
}
// Helper to get param as string
function getParamString(req, key) {
    const val = req.params[key];
    if (Array.isArray(val))
        return val[0] ?? "";
    return val ?? "";
}
// Get all users with pagination
exports.adminRouter.get("/users", async (req, res) => {
    try {
        const page = Math.max(1, Number(getQueryString(req, "page")) || 1);
        const limit = Math.min(100, Math.max(1, Number(getQueryString(req, "limit")) || 20));
        const search = getQueryString(req, "search");
        const skip = (page - 1) * limit;
        const where = search
            ? {
                OR: [
                    { email: { contains: search, mode: "insensitive" } },
                    { profile: { username: { contains: search, mode: "insensitive" } } },
                ],
            }
            : {};
        const [users, total] = await Promise.all([
            prisma_1.prisma.user.findMany({
                where,
                include: { profile: true, settings: true },
                orderBy: { createdAt: "desc" },
                skip,
                take: limit,
            }),
            prisma_1.prisma.user.count({ where }),
        ]);
        res.json({
            users: users.map((u) => ({
                id: u.id,
                email: u.email,
                provider: u.provider,
                createdAt: u.createdAt,
                profile: u.profile,
                settings: u.settings,
            })),
            pagination: { page, limit, total, pages: Math.ceil(total / limit) },
        });
    }
    catch (err) {
        console.error("Admin get users error:", err);
        res.status(500).json({ error: "Failed to load users" });
    }
});
// Get user details
exports.adminRouter.get("/users/:id", async (req, res) => {
    try {
        const user = await prisma_1.prisma.user.findUnique({
            where: { id: getParamString(req, "id") },
            include: {
                profile: true,
                settings: true,
                matchParticipations: {
                    take: 10,
                    orderBy: { joinedAt: "desc" },
                    include: { match: { include: { result: true } } },
                },
                notifications: { take: 5, orderBy: { createdAt: "desc" } },
            },
        });
        if (!user) {
            res.status(404).json({ error: "User not found" });
            return;
        }
        res.json({ user });
    }
    catch (err) {
        console.error("Admin get user error:", err);
        res.status(500).json({ error: "Failed to load user" });
    }
});
// Ban/suspend user
exports.adminRouter.post("/users/:id/ban", async (req, res) => {
    try {
        const { reason, durationDays } = req.body;
        const userId = getParamString(req, "id");
        const user = await prisma_1.prisma.user.findUnique({ where: { id: userId } });
        if (!user) {
            res.status(404).json({ error: "User not found" });
            return;
        }
        // Create a notification for the user
        await prisma_1.prisma.notification.create({
            data: {
                userId,
                type: "BAN",
                title: "Account Suspended",
                message: reason ?? "Your account has been suspended by an administrator.",
            },
        });
        res.json({ ok: true, message: "User suspended" });
    }
    catch (err) {
        console.error("Admin ban user error:", err);
        res.status(500).json({ error: "Failed to suspend user" });
    }
});
// Get all matches
exports.adminRouter.get("/matches", async (req, res) => {
    try {
        const page = Math.max(1, Number(getQueryString(req, "page")) || 1);
        const limit = Math.min(100, Math.max(1, Number(getQueryString(req, "limit")) || 20));
        const statusParam = getQueryString(req, "status");
        const skip = (page - 1) * limit;
        const where = statusParam ? { status: statusParam } : {};
        const [matches, total] = await Promise.all([
            prisma_1.prisma.match.findMany({
                where,
                include: {
                    participants: { include: { user: { include: { profile: true } } } },
                    result: true,
                },
                orderBy: { createdAt: "desc" },
                skip,
                take: limit,
            }),
            prisma_1.prisma.match.count({ where }),
        ]);
        res.json({ matches, pagination: { page, limit, total, pages: Math.ceil(total / limit) } });
    }
    catch (err) {
        console.error("Admin get matches error:", err);
        res.status(500).json({ error: "Failed to load matches" });
    }
});
// Get reports
exports.adminRouter.get("/reports", async (req, res) => {
    try {
        const page = Math.max(1, Number(getQueryString(req, "page")) || 1);
        const limit = Math.min(100, Math.max(1, Number(getQueryString(req, "limit")) || 20));
        const skip = (page - 1) * limit;
        const [reports, total] = await Promise.all([
            prisma_1.prisma.userReport.findMany({
                include: {
                    reporter: { include: { profile: true } },
                    reported: { include: { profile: true } },
                },
                orderBy: { createdAt: "desc" },
                skip,
                take: limit,
            }),
            prisma_1.prisma.userReport.count(),
        ]);
        res.json({ reports, pagination: { page, limit, total, pages: Math.ceil(total / limit) } });
    }
    catch (err) {
        console.error("Admin get reports error:", err);
        res.status(500).json({ error: "Failed to load reports" });
    }
});
// Resolve report
exports.adminRouter.post("/reports/:id/resolve", async (req, res) => {
    try {
        const { action } = req.body;
        const reportId = getParamString(req, "id");
        const report = await prisma_1.prisma.userReport.findUnique({ where: { id: reportId } });
        if (!report) {
            res.status(404).json({ error: "Report not found" });
            return;
        }
        await prisma_1.prisma.userReport.update({
            where: { id: reportId },
            data: { /* add resolvedAt/resolvedBy fields when available */},
        });
        // Notify reporter
        await prisma_1.prisma.notification.create({
            data: {
                userId: report.reporterId,
                type: "REPORT_RESOLVED",
                title: "Report Resolved",
                message: `Your report was ${action.toLowerCase()}.`,
            },
        });
        res.json({ ok: true });
    }
    catch (err) {
        console.error("Admin resolve report error:", err);
        res.status(500).json({ error: "Failed to resolve report" });
    }
});
// Get system stats
exports.adminRouter.get("/stats", async (req, res) => {
    try {
        const [totalUsers, totalMatches, activeUsersToday, avgElo, totalReps, recentSignups,] = await Promise.all([
            prisma_1.prisma.user.count(),
            prisma_1.prisma.match.count(),
            prisma_1.prisma.user.count({
                where: {
                    updatedAt: { gte: new Date(Date.now() - 24 * 60 * 60 * 1000) },
                },
            }),
            prisma_1.prisma.userProfile.aggregate({ _avg: { elo: true } }),
            prisma_1.prisma.userProfile.aggregate({ _sum: { totalReps: true } }),
            prisma_1.prisma.user.groupBy({
                by: ["createdAt"],
                where: { createdAt: { gte: new Date(Date.now() - 7 * 24 * 60 * 60 * 1000) } },
                _count: true,
            }),
        ]);
        res.json({
            stats: {
                totalUsers,
                totalMatches,
                activeUsersToday,
                avgElo: Math.round(avgElo._avg.elo ?? 1000),
                totalReps: totalReps._sum.totalReps ?? 0,
                recentSignups,
            },
        });
    }
    catch (err) {
        console.error("Admin stats error:", err);
        res.status(500).json({ error: "Failed to load stats" });
    }
});
