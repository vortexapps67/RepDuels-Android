"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.SupabaseSigninSchema = exports.SupabaseSignupSchema = exports.SupabaseExchangeSchema = exports.ReportUserSchema = exports.RepSubmissionSchema = exports.UpdateSettingsSchema = exports.UpdateProfileSchema = exports.LoginSchema = exports.RegisterSchema = void 0;
const zod_1 = require("zod");
exports.RegisterSchema = zod_1.z.object({
    email: zod_1.z.string().email("Invalid email address").max(255),
    password: zod_1.z
        .string()
        .min(8, "Password must be at least 8 characters")
        .max(128, "Password too long"),
    username: zod_1.z
        .string()
        .min(3, "Username must be at least 3 characters")
        .max(24, "Username must be at most 24 characters")
        .regex(/^[a-zA-Z0-9_]+$/, "Username may only contain letters, numbers, and underscores"),
    country: zod_1.z.string().length(2, "Use 2-letter ISO country code").toUpperCase().default("US"),
});
exports.LoginSchema = zod_1.z.object({
    email: zod_1.z.string().email("Invalid email address"),
    password: zod_1.z.string().min(1, "Password is required"),
});
exports.UpdateProfileSchema = zod_1.z.object({
    username: zod_1.z
        .string()
        .min(3)
        .max(24)
        .regex(/^[a-zA-Z0-9_]+$/)
        .optional(),
    country: zod_1.z.string().length(2).toUpperCase().optional(),
    bio: zod_1.z.string().max(240).optional(),
    avatarUrl: zod_1.z.string().max(500000).nullable().optional(),
});
exports.UpdateSettingsSchema = zod_1.z.object({
    soundEnabled: zod_1.z.boolean().optional(),
    notificationsEnabled: zod_1.z.boolean().optional(),
    publicProfile: zod_1.z.boolean().optional(),
    preferredDuration: zod_1.z.number().int().min(30).max(180).optional(),
    theme: zod_1.z.enum(["dark-crimson", "obsidian"]).optional(),
});
exports.RepSubmissionSchema = zod_1.z.object({
    matchId: zod_1.z.string().min(1),
    repNumber: zod_1.z.number().int().positive(),
    timestampMs: zod_1.z.number().positive(),
    durationMs: zod_1.z.number().min(300).max(15000),
    minElbowAngle: zod_1.z.number().min(20).max(140),
    maxElbowAngle: zod_1.z.number().min(120).max(185),
    avgVisibility: zod_1.z.number().min(0).max(1),
    alignmentScore: zod_1.z.number().min(0).max(1),
    stateSequence: zod_1.z.array(zod_1.z.enum(["UP_POSITION", "DESCENDING", "BOTTOM_POSITION", "ASCENDING", "REP_COMPLETED"])),
});
exports.ReportUserSchema = zod_1.z.object({
    reportedUserId: zod_1.z.string().min(1),
    matchId: zod_1.z.string().optional(),
    reason: zod_1.z.enum(["CHEATING", "ABUSE", "INAPPROPRIATE_VIDEO", "OTHER"]),
    details: zod_1.z.string().max(500).optional(),
});
exports.SupabaseExchangeSchema = zod_1.z.object({
    accessToken: zod_1.z.string().min(1, "Supabase access token is required"),
});
exports.SupabaseSignupSchema = zod_1.z.object({
    email: zod_1.z.string().email("Invalid email address").max(255),
    password: zod_1.z.string().min(8, "Password must be at least 8 characters").max(128),
    username: zod_1.z.string().min(3).max(24).regex(/^[a-zA-Z0-9_]+$/),
    country: zod_1.z.string().length(2).toUpperCase().default("US"),
});
exports.SupabaseSigninSchema = zod_1.z.object({
    email: zod_1.z.string().email("Invalid email address"),
    password: zod_1.z.string().min(1, "Password is required"),
});
