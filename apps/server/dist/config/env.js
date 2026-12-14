"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.env = void 0;
const dotenv_1 = __importDefault(require("dotenv"));
const path_1 = __importDefault(require("path"));
dotenv_1.default.config({ path: path_1.default.resolve(process.cwd(), "../../.env") });
dotenv_1.default.config();
exports.env = {
    // Server
    PORT: Number(process.env.PORT ?? 4000),
    NODE_ENV: process.env.NODE_ENV ?? "development",
    CORS_ORIGIN: process.env.CORS_ORIGIN ?? "http://localhost:3000",
    // Auth
    JWT_SECRET: process.env.JWT_SECRET ?? "repduel-dev-secret-change-in-production",
    JWT_EXPIRES_IN: process.env.JWT_EXPIRES_IN ?? "7d",
    GOOGLE_CLIENT_ID: process.env.GOOGLE_CLIENT_ID ?? "",
    FIREBASE_PROJECT_ID: process.env.FIREBASE_PROJECT_ID ?? "",
    // Database
    DATABASE_URL: process.env.DATABASE_URL ?? "",
    // Supabase
    SUPABASE_URL: process.env.SUPABASE_URL ?? "https://dfbebwajfbmeqzkxnmej.supabase.co",
    SUPABASE_PUBLISHABLE_KEY: process.env.SUPABASE_PUBLISHABLE_KEY ?? "sb_publishable_YOUR_PUBLISHABLE_KEY",
    SUPABASE_SECRET_KEY: process.env.SUPABASE_SECRET_KEY ?? "sb_secret_YOUR_SECRET_KEY",
    SUPABASE_JWKS_URL: process.env.SUPABASE_JWKS_URL ?? "https://dfbebwajfbmeqzkxnmej.supabase.co/auth/v1/.well-known/jwks.json",
    // NVIDIA
    NVIDIA_API_KEY: process.env.NVIDIA_API_KEY ?? "",
};
if (exports.env.NODE_ENV === "production" && exports.env.JWT_SECRET.includes("dev-secret")) {
    throw new Error("JWT_SECRET must be set to a strong secret in production.");
}
// Validate required config in production
if (exports.env.NODE_ENV === "production") {
    const required = [
        "DATABASE_URL",
        "JWT_SECRET",
        "SUPABASE_URL",
        "SUPABASE_SECRET_KEY",
    ];
    for (const key of required) {
        if (!exports.env[key]) {
            console.warn(`[ENV] Missing required config: ${key}`);
        }
    }
}
