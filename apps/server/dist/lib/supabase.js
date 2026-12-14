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
exports.supabasePublic = exports.supabaseAdmin = void 0;
exports.verifySupabaseToken = verifySupabaseToken;
exports.resolveSupabaseUser = resolveSupabaseUser;
exports.getSupabaseUser = getSupabaseUser;
exports.createSupabaseUser = createSupabaseUser;
const crypto_1 = __importDefault(require("crypto"));
const supabase_js_1 = require("@supabase/supabase-js");
const env_1 = require("../config/env");
// Server-side Supabase client with service role key (bypasses RLS)
exports.supabaseAdmin = (0, supabase_js_1.createClient)(env_1.env.SUPABASE_URL, env_1.env.SUPABASE_SECRET_KEY, {
    auth: {
        autoRefreshToken: false,
        persistSession: false,
    },
});
// Client for public operations (with anon key)
exports.supabasePublic = (0, supabase_js_1.createClient)(env_1.env.SUPABASE_URL, env_1.env.SUPABASE_PUBLISHABLE_KEY, {
    auth: {
        autoRefreshToken: false,
        persistSession: false,
    },
});
let jwksCache = null;
const JWKS_TTL_MS = 10 * 60 * 1000;
async function getJwks() {
    if (jwksCache && Date.now() - jwksCache.fetchedAt < JWKS_TTL_MS) {
        return jwksCache.keys;
    }
    const response = await fetch(env_1.env.SUPABASE_JWKS_URL);
    if (!response.ok)
        throw new Error("Failed to fetch Supabase JWKS");
    const data = (await response.json());
    jwksCache = { keys: data.keys ?? [], fetchedAt: Date.now() };
    return jwksCache.keys;
}
/**
 * Verify a Supabase access token against the project's JWKS.
 * Supports both RS256 (RSA) and ES256 (P-256 ECDSA) signing keys.
 */
async function verifySupabaseToken(token) {
    try {
        const [headerB64, payloadB64, signatureB64] = token.split(".");
        if (!headerB64 || !payloadB64 || !signatureB64) {
            throw new Error("Invalid token format");
        }
        const header = JSON.parse(Buffer.from(headerB64, "base64url").toString());
        const payload = JSON.parse(Buffer.from(payloadB64, "base64url").toString());
        if (payload.exp && payload.exp * 1000 < Date.now()) {
            throw new Error("Token expired");
        }
        if (payload.aud !== "authenticated") {
            throw new Error("Invalid audience");
        }
        if (payload.iss !== `${env_1.env.SUPABASE_URL}/auth/v1`) {
            throw new Error("Invalid issuer");
        }
        const keys = await getJwks();
        const jwk = keys.find((k) => k.kid === header.kid) ?? (keys.length === 1 ? keys[0] : undefined);
        if (!jwk)
            throw new Error("Signing key not found");
        const signingInput = Buffer.from(`${headerB64}.${payloadB64}`);
        const signature = Buffer.from(signatureB64, "base64url");
        if (header.alg === "RS256" || jwk.kty === "RSA") {
            const publicKey = crypto_1.default.createPublicKey({
                key: { kty: "RSA", n: jwk.n, e: jwk.e },
                format: "jwk",
            });
            if (!crypto_1.default.verify("RSA-SHA256", signingInput, publicKey, signature)) {
                throw new Error("Invalid token signature");
            }
        }
        else if (header.alg === "ES256" || jwk.kty === "EC") {
            const publicKey = crypto_1.default.createPublicKey({
                key: { kty: "EC", crv: jwk.crv ?? "P-256", x: jwk.x, y: jwk.y },
                format: "jwk",
            });
            if (!crypto_1.default.verify("sha256", signingInput, { key: publicKey, dsaEncoding: "ieee-p1363" }, signature)) {
                throw new Error("Invalid token signature");
            }
        }
        else {
            throw new Error(`Unsupported signing algorithm: ${header.alg}`);
        }
        return {
            valid: true,
            payload: {
                sub: payload.sub,
                email: payload.email,
                role: payload.role,
                aal: payload.aal,
                session_id: payload.session_id,
            },
        };
    }
    catch (error) {
        return {
            valid: false,
            error: error instanceof Error ? error.message : "Token verification failed",
        };
    }
}
/**
 * Resolve the local (Prisma) user id for a Supabase access token.
 */
async function resolveSupabaseUser(token) {
    const verification = await verifySupabaseToken(token);
    if (!verification.valid || !verification.payload) {
        return { valid: false, error: verification.error };
    }
    const { sub, email } = verification.payload;
    // Imported lazily to avoid a circular import with lib/prisma → env
    const { prisma } = await Promise.resolve().then(() => __importStar(require("./prisma")));
    const user = await prisma.user.findFirst({
        where: {
            OR: [
                { supabaseUserId: sub },
                ...(email ? [{ email: email.toLowerCase() }] : []),
            ],
        },
    });
    if (!user)
        return { valid: false, error: "User not found" };
    return { valid: true, user };
}
/**
 * Get user by Supabase user ID
 */
async function getSupabaseUser(userId) {
    const { data, error } = await exports.supabaseAdmin.auth.admin.getUserById(userId);
    if (error)
        throw error;
    return data.user;
}
/**
 * Create a user in Supabase Auth
 */
async function createSupabaseUser(email, password, metadata) {
    const { data, error } = await exports.supabaseAdmin.auth.admin.createUser({
        email,
        password,
        email_confirm: true,
        user_metadata: metadata,
    });
    if (error)
        throw error;
    return data.user;
}
