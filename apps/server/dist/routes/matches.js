"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.matchesRouter = void 0;
const express_1 = require("express");
const prisma_1 = require("../lib/prisma");
const auth_1 = require("../middleware/auth");
exports.matchesRouter = (0, express_1.Router)();
exports.matchesRouter.get("/recent", auth_1.requireAuth, async (req, res) => {
    try {
        const participations = await prisma_1.prisma.matchParticipant.findMany({
            where: { userId: req.userId },
            orderBy: { joinedAt: "desc" },
            take: 20,
            include: {
                match: {
                    include: {
                        result: true,
                        participants: {
                            include: {
                                user: {
                                    select: {
                                        id: true,
                                        profile: {
                                            select: { username: true, country: true, avatarUrl: true, elo: true },
                                        },
                                    },
                                },
                            },
                        },
                    },
                },
            },
        });
        res.json({ matches: participations.map((p) => p.match) });
    }
    catch (err) {
        console.error("Recent matches error:", err);
        res.status(500).json({ error: "Failed to load match history" });
    }
});
exports.matchesRouter.get("/:matchId", auth_1.requireAuth, async (req, res) => {
    try {
        const match = await prisma_1.prisma.match.findUnique({
            where: { id: String(req.params.matchId) },
            include: {
                result: true,
                participants: {
                    include: {
                        user: {
                            select: {
                                id: true,
                                profile: {
                                    select: {
                                        username: true,
                                        country: true,
                                        avatarUrl: true,
                                        elo: true,
                                        rankTitle: true,
                                    },
                                },
                            },
                        },
                    },
                },
            },
        });
        if (!match) {
            res.status(404).json({ error: "Match not found" });
            return;
        }
        res.json({ match });
    }
    catch (err) {
        console.error("Get match error:", err);
        res.status(500).json({ error: "Failed to load match" });
    }
});
