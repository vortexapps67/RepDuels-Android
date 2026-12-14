"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.getRankTitle = getRankTitle;
exports.getPeriodKeys = getPeriodKeys;
exports.persistMatchCompletion = persistMatchCompletion;
const prisma_1 = require("../lib/prisma");
function getRankTitle(elo) {
    if (elo >= 1800)
        return "Apex Titan";
    if (elo >= 1500)
        return "Elite Striker";
    if (elo >= 1300)
        return "Vanguard";
    if (elo >= 1150)
        return "Challenger";
    return "Contender";
}
function getPeriodKeys(date = new Date()) {
    const year = date.getUTCFullYear();
    const month = String(date.getUTCMonth() + 1).padStart(2, "0");
    // ISO week calculation
    const temp = new Date(Date.UTC(year, date.getUTCMonth(), date.getUTCDate()));
    const dayNum = temp.getUTCDay() || 7;
    temp.setUTCDate(temp.getUTCDate() + 4 - dayNum);
    const yearStart = new Date(Date.UTC(temp.getUTCFullYear(), 0, 1));
    const weekNo = Math.ceil(((temp.getTime() - yearStart.getTime()) / 86400000 + 1) / 7);
    return {
        globalKey: "ALL_TIME",
        weeklyKey: `${temp.getUTCFullYear()}-W${String(weekNo).padStart(2, "0")}`,
        monthlyKey: `${year}-${month}`,
    };
}
function calculateEloDelta(playerElo, opponentElo, score) {
    const k = 32;
    const expected = 1 / (1 + Math.pow(10, (opponentElo - playerElo) / 400));
    return Math.round(k * (score - expected));
}
async function persistMatchCompletion(snapshot) {
    if (snapshot.participants.length !== 2)
        return;
    const [p1, p2] = snapshot.participants;
    const repDifference = Math.abs(p1.reps - p2.reps);
    const dbStatus = snapshot.status === "FORFEITED" ? "FORFEITED" : "COMPLETED";
    const { globalKey, weeklyKey, monthlyKey } = getPeriodKeys();
    await prisma_1.prisma.$transaction(async (tx) => {
        await tx.match.update({
            where: { id: snapshot.matchId },
            data: {
                status: dbStatus,
                endedAt: new Date(),
            },
        });
        for (const p of [p1, p2]) {
            await tx.matchParticipant.update({
                where: {
                    matchId_userId: { matchId: snapshot.matchId, userId: p.userId },
                },
                data: {
                    verifiedReps: p.reps,
                    rejectedReps: p.rejectedReps,
                    avgConfidence: p.confidence,
                    disconnected: !p.connected,
                    forfeited: snapshot.endReason === "DISCONNECT_FORFEIT" && snapshot.winnerId !== p.userId,
                },
            });
        }
        await tx.matchResult.upsert({
            where: { matchId: snapshot.matchId },
            update: {
                winnerId: snapshot.winnerId,
                isDraw: snapshot.isDraw,
                repDifference,
                durationSeconds: snapshot.durationSeconds,
                endReason: snapshot.endReason ?? "TIME_UP",
            },
            create: {
                matchId: snapshot.matchId,
                winnerId: snapshot.winnerId,
                isDraw: snapshot.isDraw,
                repDifference,
                durationSeconds: snapshot.durationSeconds,
                endReason: snapshot.endReason ?? "TIME_UP",
            },
        });
        const prof1 = await tx.userProfile.findUnique({ where: { userId: p1.userId } });
        const prof2 = await tx.userProfile.findUnique({ where: { userId: p2.userId } });
        if (!prof1 || !prof2)
            return;
        const score1 = snapshot.isDraw ? 0.5 : snapshot.winnerId === p1.userId ? 1 : 0;
        const score2 = snapshot.isDraw ? 0.5 : snapshot.winnerId === p2.userId ? 1 : 0;
        const delta1 = calculateEloDelta(prof1.elo, prof2.elo, score1);
        const delta2 = calculateEloDelta(prof2.elo, prof1.elo, score2);
        const updates = [
            { p: p1, prof: prof1, score: score1, delta: delta1, opp: p2 },
            { p: p2, prof: prof2, score: score2, delta: delta2, opp: p1 },
        ];
        const allAchievements = await tx.achievement.findMany();
        for (const item of updates) {
            const nextElo = Math.max(100, item.prof.elo + item.delta);
            const isWin = item.score === 1;
            const isLoss = item.score === 0;
            const isDraw = item.score === 0.5;
            const nextWinStreak = isWin ? item.prof.winStreak + 1 : 0;
            const nextBestStreak = Math.max(item.prof.bestStreak, nextWinStreak);
            const nextTotalMatches = item.prof.totalMatches + 1;
            const nextWins = item.prof.wins + (isWin ? 1 : 0);
            const nextTotalReps = item.prof.totalReps + item.p.reps;
            const nextBestMatchReps = Math.max(item.prof.bestMatchReps, item.p.reps);
            await tx.userProfile.update({
                where: { userId: item.p.userId },
                data: {
                    elo: nextElo,
                    rankTitle: getRankTitle(nextElo),
                    totalMatches: nextTotalMatches,
                    wins: nextWins,
                    losses: item.prof.losses + (isLoss ? 1 : 0),
                    draws: item.prof.draws + (isDraw ? 1 : 0),
                    totalReps: nextTotalReps,
                    bestMatchReps: nextBestMatchReps,
                    winStreak: nextWinStreak,
                    bestStreak: nextBestStreak,
                },
            });
            const periods = [
                { period: "GLOBAL", key: globalKey },
                { period: "WEEKLY", key: weeklyKey },
                { period: "MONTHLY", key: monthlyKey },
            ];
            for (const { period, key } of periods) {
                await tx.leaderboardEntry.upsert({
                    where: {
                        userId_period_periodKey: {
                            userId: item.p.userId,
                            period,
                            periodKey: key,
                        },
                    },
                    update: {
                        country: item.prof.country,
                        wins: { increment: isWin ? 1 : 0 },
                        losses: { increment: isLoss ? 1 : 0 },
                        totalMatches: { increment: 1 },
                        verifiedReps: { increment: item.p.reps },
                        elo: nextElo,
                    },
                    create: {
                        userId: item.p.userId,
                        period,
                        periodKey: key,
                        country: item.prof.country,
                        wins: isWin ? 1 : 0,
                        losses: isLoss ? 1 : 0,
                        totalMatches: 1,
                        verifiedReps: item.p.reps,
                        elo: nextElo,
                    },
                });
            }
            // Check and unlock achievements
            for (const ach of allAchievements) {
                let unlocked = false;
                if (ach.category === "MATCHES" && nextTotalMatches >= ach.threshold)
                    unlocked = true;
                if (ach.category === "WINS" && nextWins >= ach.threshold)
                    unlocked = true;
                if (ach.category === "REPS" && nextTotalReps >= ach.threshold)
                    unlocked = true;
                if (ach.category === "STREAK" && nextBestStreak >= ach.threshold)
                    unlocked = true;
                if (ach.category === "SINGLE_MATCH" && item.p.reps >= ach.threshold)
                    unlocked = true;
                if (unlocked) {
                    await tx.userAchievement.upsert({
                        where: {
                            userId_achievementId: {
                                userId: item.p.userId,
                                achievementId: ach.id,
                            },
                        },
                        update: {},
                        create: {
                            userId: item.p.userId,
                            achievementId: ach.id,
                        },
                    });
                }
            }
            const outcomeText = snapshot.isDraw
                ? `Draw against ${item.opp.username} (${item.p.reps} - ${item.opp.reps})`
                : isWin
                    ? `Victory over ${item.opp.username} (${item.p.reps} - ${item.opp.reps})`
                    : `Defeat to ${item.opp.username} (${item.p.reps} - ${item.opp.reps})`;
            await tx.notification.create({
                data: {
                    userId: item.p.userId,
                    type: "MATCH_RESULT",
                    title: snapshot.isDraw ? "Duel Drawn" : isWin ? "Duel Victory!" : "Duel Completed",
                    message: outcomeText,
                },
            });
        }
    });
}
