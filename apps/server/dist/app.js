"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.createApp = createApp;
const cors_1 = __importDefault(require("cors"));
const express_1 = __importDefault(require("express"));
const express_rate_limit_1 = __importDefault(require("express-rate-limit"));
const helmet_1 = __importDefault(require("helmet"));
const env_1 = require("./config/env");
const auth_1 = require("./routes/auth");
const leaderboard_1 = require("./routes/leaderboard");
const matches_1 = require("./routes/matches");
const practice_1 = require("./routes/practice");
const users_1 = require("./routes/users");
const admin_1 = require("./routes/admin");
const ai_1 = require("./routes/ai");
function createApp() {
    const app = (0, express_1.default)();
    // Trust proxy for Railway/Render/Fly.io
    app.set("trust proxy", 1);
    app.use((0, helmet_1.default)({
        crossOriginResourcePolicy: { policy: "cross-origin" },
    }));
    // CORS - support multiple origins and regex for Vercel preview deployments
    const allowedOrigins = env_1.env.CORS_ORIGIN.split(",").map((s) => s.trim());
    const corsOptions = {
        origin: (origin, callback) => {
            // Allow requests with no origin (mobile apps, curl, etc.)
            if (!origin)
                return callback(null, true);
            // Check exact match
            if (allowedOrigins.includes(origin))
                return callback(null, true);
            // Allow Vercel preview deployments (vercel.app subdomains)
            if (origin.endsWith(".vercel.app") && allowedOrigins.some(o => o.includes("vercel.app"))) {
                return callback(null, true);
            }
            callback(new Error("Not allowed by CORS"));
        },
        credentials: true,
        methods: ["GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"],
        allowedHeaders: ["Content-Type", "Authorization", "X-Requested-With"],
    };
    app.use((0, cors_1.default)(corsOptions));
    app.use(express_1.default.json({ limit: "1mb" }));
    const apiLimiter = (0, express_rate_limit_1.default)({
        windowMs: 15 * 60 * 1000,
        max: 300,
        standardHeaders: true,
        legacyHeaders: false,
    });
    const authLimiter = (0, express_rate_limit_1.default)({
        windowMs: 15 * 60 * 1000,
        max: 40,
        standardHeaders: true,
        legacyHeaders: false,
    });
    app.use("/api", apiLimiter);
    app.use("/api/auth", authLimiter, auth_1.authRouter);
    app.use("/api/users", users_1.usersRouter);
    app.use("/api/matches", matches_1.matchesRouter);
    app.use("/api/practice", practice_1.practiceRouter);
    app.use("/api/leaderboard", leaderboard_1.leaderboardRouter);
    app.use("/api/admin", admin_1.adminRouter);
    app.use("/api/ai", ai_1.aiRouter);
    // Health check (no rate limit)
    app.get("/api/health", (_req, res) => {
        res.json({ status: "ok", service: "repduel-server", timestamp: new Date().toISOString() });
    });
    // Database health check
    app.get("/api/health/db", async (_req, res) => {
        try {
            const { prisma } = await Promise.resolve().then(() => __importStar(require("./lib/prisma")));
            await prisma.$queryRaw `SELECT 1`;
            res.json({ status: "ok", database: "connected" });
        }
        catch (e) {
            res.status(503).json({ status: "error", database: "disconnected" });
        }
    });
    return app;
}
