"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
exports.authRouter = void 0;
const express_1 = require("express");
const bcryptjs_1 = __importDefault(require("bcryptjs"));
const google_auth_library_1 = require("google-auth-library");
const shared_1 = require("@repduel/shared");
const prisma_1 = require("../lib/prisma");
const jwt_1 = require("../lib/jwt");
const env_1 = require("../config/env");
const auth_1 = require("../middleware/auth");
const supabase_1 = require("../lib/supabase");
const app_1 = require("firebase-admin/app");
const auth_2 = require("firebase-admin/auth");
exports.authRouter = (0, express_1.Router)();
const googleClient = env_1.env.GOOGLE_CLIENT_ID ? new google_auth_library_1.OAuth2Client(env_1.env.GOOGLE_CLIENT_ID) : null;
const ADMIN_EMAIL = "akshanshsinha890@gmail.com";
// Initialize Firebase Admin for verifying Firebase ID tokens
let firebaseAdminApp = null;
if (env_1.env.FIREBASE_PROJECT_ID && !(0, app_1.getApps)().length) {
    firebaseAdminApp = (0, app_1.initializeApp)({
        projectId: env_1.env.FIREBASE_PROJECT_ID,
    });
}
const firebaseAuth = firebaseAdminApp ? (0, auth_2.getAuth)(firebaseAdminApp) : null;
exports.authRouter.post("/register", async (req, res) => {
    const parsed = shared_1.RegisterSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: parsed.error.issues[0]?.message ?? "Invalid input" });
        return;
    }
    const { email, password, username, country } = parsed.data;
    const normalizedEmail = email.toLowerCase().trim();
    try {
        const existingEmail = await prisma_1.prisma.user.findUnique({ where: { email: normalizedEmail } });
        if (existingEmail) {
            res.status(409).json({ error: "An account with this email already exists" });
            return;
        }
        const existingUsername = await prisma_1.prisma.userProfile.findUnique({ where: { username } });
        if (existingUsername) {
            res.status(409).json({ error: "Username is already taken" });
            return;
        }
        const passwordHash = await bcryptjs_1.default.hash(password, 12);
        const user = await prisma_1.prisma.user.create({
            data: {
                email: normalizedEmail,
                passwordHash,
                provider: "EMAIL",
                profile: {
                    create: {
                        username,
                        country,
                    },
                },
                settings: {
                    create: {},
                },
            },
            include: {
                profile: true,
                settings: true,
            },
        });
        const isAdminEmail = user.email === ADMIN_EMAIL;
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.status(201).json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Register error:", err);
        res.status(500).json({ error: "Failed to create account" });
    }
});
exports.authRouter.post("/login", async (req, res) => {
    const parsed = shared_1.LoginSchema.safeParse(req.body);
    if (!parsed.success) {
        res.status(400).json({ error: parsed.error.issues[0]?.message ?? "Invalid credentials" });
        return;
    }
    const normalizedEmail = parsed.data.email.toLowerCase().trim();
    try {
        const user = await prisma_1.prisma.user.findUnique({
            where: { email: normalizedEmail },
            include: { profile: true, settings: true },
        });
        if (!user || !user.passwordHash) {
            res.status(401).json({ error: "Invalid email or password" });
            return;
        }
        const validPassword = await bcryptjs_1.default.compare(parsed.data.password, user.passwordHash);
        if (!validPassword) {
            res.status(401).json({ error: "Invalid email or password" });
            return;
        }
        const isAdminEmail = user.email === ADMIN_EMAIL;
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Login error:", err);
        res.status(500).json({ error: "Failed to authenticate" });
    }
});
exports.authRouter.post("/google", async (req, res) => {
    if (!googleClient || !env_1.env.GOOGLE_CLIENT_ID) {
        res.status(501).json({ error: "Google authentication is not configured on this server" });
        return;
    }
    const { idToken } = req.body;
    if (!idToken) {
        res.status(400).json({ error: "Missing Google idToken" });
        return;
    }
    try {
        const ticket = await googleClient.verifyIdToken({
            idToken,
            audience: env_1.env.GOOGLE_CLIENT_ID,
        });
        const payload = ticket.getPayload();
        if (!payload?.email || !payload.sub) {
            res.status(401).json({ error: "Invalid Google token" });
            return;
        }
        const normalizedEmail = payload.email.toLowerCase();
        const isAdminEmail = normalizedEmail === ADMIN_EMAIL;
        let user = await prisma_1.prisma.user.findFirst({
            where: { OR: [{ googleId: payload.sub }, { email: normalizedEmail }] },
            include: { profile: true, settings: true },
        });
        if (!user) {
            const baseUsername = (payload.name ?? normalizedEmail.split("@")[0])
                .replace(/[^a-zA-Z0-9_]/g, "")
                .slice(0, 18) || "duelist";
            const suffix = Math.floor(1000 + Math.random() * 9000);
            user = await prisma_1.prisma.user.create({
                data: {
                    email: normalizedEmail,
                    googleId: payload.sub,
                    provider: "GOOGLE",
                    profile: {
                        create: {
                            username: `${baseUsername}_${suffix}`,
                            avatarUrl: payload.picture ?? null,
                            country: "US",
                        },
                    },
                    settings: { create: {} },
                },
                include: { profile: true, settings: true },
            });
        }
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Google auth error:", err);
        res.status(401).json({ error: "Google authentication failed" });
    }
});
exports.authRouter.get("/me", auth_1.requireAuth, async (req, res) => {
    try {
        const user = await prisma_1.prisma.user.findUnique({
            where: { id: req.userId },
            include: {
                profile: true,
                settings: true,
            },
        });
        if (!user) {
            res.status(404).json({ error: "User not found" });
            return;
        }
        res.json({
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: req.isAdmin ?? false },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Me error:", err);
        res.status(500).json({ error: "Failed to load user" });
    }
});
/**
 * Exchange Supabase access token for internal JWT
 * Used when user signs in via Supabase on the client
 */
exports.authRouter.post("/supabase/exchange", async (req, res) => {
    const { accessToken } = req.body;
    if (!accessToken) {
        res.status(400).json({ error: "Missing Supabase access token" });
        return;
    }
    try {
        // Verify the Supabase token
        const verification = await (0, supabase_1.verifySupabaseToken)(accessToken);
        if (!verification.valid) {
            res.status(401).json({ error: verification.error });
            return;
        }
        const { sub: supabaseUserId, email } = verification.payload;
        const normalizedEmail = (email ?? "").toLowerCase();
        if (!normalizedEmail) {
            res.status(401).json({ error: "Token is missing an email address" });
            return;
        }
        // Find or create user in our database
        let user = await prisma_1.prisma.user.findFirst({
            where: {
                OR: [
                    { supabaseUserId },
                    { email: normalizedEmail },
                ],
            },
            include: { profile: true, settings: true },
        });
        if (!user) {
            // Create user in Supabase Auth if needed, then in our DB
            const baseUsername = (normalizedEmail.split("@")[0]).replace(/[^a-zA-Z0-9_]/g, "").slice(0, 18) || "duelist";
            const suffix = Math.floor(1000 + Math.random() * 9000);
            user = await prisma_1.prisma.user.create({
                data: {
                    email: normalizedEmail,
                    supabaseUserId,
                    provider: "SUPABASE",
                    profile: {
                        create: {
                            username: `${baseUsername}_${suffix}`,
                            country: "US",
                        },
                    },
                    settings: { create: {} },
                },
                include: { profile: true, settings: true },
            });
        }
        else if (!user.supabaseUserId) {
            // Link existing user to Supabase
            user = await prisma_1.prisma.user.update({
                where: { id: user.id },
                data: { supabaseUserId },
                include: { profile: true, settings: true },
            });
        }
        const isAdminEmail = normalizedEmail === ADMIN_EMAIL;
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Supabase exchange error:", err);
        res.status(401).json({ error: "Supabase authentication failed" });
    }
});
/**
 * Sign up with Supabase - creates user in Supabase Auth and our database
 */
exports.authRouter.post("/supabase/signup", async (req, res) => {
    const { email, password, username, country } = req.body;
    if (!email || !password || !username) {
        res.status(400).json({ error: "Email, password, and username are required" });
        return;
    }
    const normalizedEmail = email.toLowerCase().trim();
    try {
        // Check if user exists in our DB
        const existingEmail = await prisma_1.prisma.user.findUnique({ where: { email: normalizedEmail } });
        if (existingEmail) {
            res.status(409).json({ error: "An account with this email already exists" });
            return;
        }
        const existingUsername = await prisma_1.prisma.userProfile.findUnique({ where: { username } });
        if (existingUsername) {
            res.status(409).json({ error: "Username is already taken" });
            return;
        }
        // Create user in Supabase Auth
        const { data: supabaseData, error: supabaseError } = await supabase_1.supabaseAdmin.auth.admin.createUser({
            email: normalizedEmail,
            password,
            email_confirm: true,
            user_metadata: { username, country: country || "US" },
        });
        if (supabaseError || !supabaseData.user) {
            res.status(400).json({ error: supabaseError?.message ?? "Failed to create Supabase user" });
            return;
        }
        const supabaseUserId = supabaseData.user.id;
        // Create user in our database
        const user = await prisma_1.prisma.user.create({
            data: {
                email: normalizedEmail,
                supabaseUserId,
                provider: "SUPABASE",
                profile: {
                    create: {
                        username,
                        country: country || "US",
                    },
                },
                settings: { create: {} },
            },
            include: { profile: true, settings: true },
        });
        const isAdminEmail = normalizedEmail === ADMIN_EMAIL;
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.status(201).json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Supabase signup error:", err);
        res.status(500).json({ error: "Failed to create account" });
    }
});
/**
 * Exchange Firebase ID token for internal JWT.
 * Verifies the Firebase ID token with Firebase Admin SDK, then finds or
 * creates the user in our database (Prisma) and returns our custom JWT.
 */
exports.authRouter.post("/firebase/exchange", async (req, res) => {
    const { idToken, username, country } = req.body;
    if (!idToken) {
        res.status(400).json({ error: "Missing Firebase ID token" });
        return;
    }
    if (!firebaseAuth) {
        res.status(501).json({ error: "Firebase authentication is not configured on this server" });
        return;
    }
    try {
        const decoded = await firebaseAuth.verifyIdToken(idToken);
        if (!decoded.email || !decoded.uid) {
            res.status(401).json({ error: "Invalid Firebase token" });
            return;
        }
        const normalizedEmail = decoded.email.toLowerCase();
        const isAdminEmail = normalizedEmail === ADMIN_EMAIL;
        // Find or create user in our database
        let user = await prisma_1.prisma.user.findFirst({
            where: {
                OR: [{ email: normalizedEmail }, { firebaseUid: decoded.uid }],
            },
            include: { profile: true, settings: true },
        });
        const resolvedUsername = (username ?? decoded.name ?? normalizedEmail.split("@")[0]) || "duelist";
        const resolvedCountry = country ?? "US";
        if (!user) {
            const baseUsername = resolvedUsername
                .replace(/[^a-zA-Z0-9_]/g, "")
                .slice(0, 18) || "duelist";
            const suffix = Math.floor(1000 + Math.random() * 9000);
            user = await prisma_1.prisma.user.create({
                data: {
                    email: normalizedEmail,
                    firebaseUid: decoded.uid,
                    provider: "FIREBASE",
                    profile: {
                        create: {
                            username: `${baseUsername}_${suffix}`,
                            avatarUrl: decoded.picture ?? null,
                            country: resolvedCountry,
                        },
                    },
                    settings: { create: {} },
                },
                include: { profile: true, settings: true },
            });
        }
        else if (!user.firebaseUid) {
            // Link existing user to Firebase
            user = await prisma_1.prisma.user.update({
                where: { id: user.id },
                data: { firebaseUid: decoded.uid },
                include: { profile: true, settings: true },
            });
        }
        else if (username && user.profile?.username !== resolvedUsername) {
            // Update display name if provided
            user = await prisma_1.prisma.user.update({
                where: { id: user.id },
                data: {
                    profile: {
                        update: { username: resolvedUsername },
                    },
                },
                include: { profile: true, settings: true },
            });
        }
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Firebase exchange error:", err);
        res.status(401).json({ error: "Firebase authentication failed" });
    }
});
/**
 * Sign in with Supabase - sign in using email/password via Supabase
 */
exports.authRouter.post("/supabase/signin", async (req, res) => {
    const { email, password } = req.body;
    if (!email || !password) {
        res.status(400).json({ error: "Email and password are required" });
        return;
    }
    const normalizedEmail = email.toLowerCase().trim();
    try {
        // Sign in with Supabase
        const { data, error } = await supabase_1.supabaseAdmin.auth.signInWithPassword({
            email: normalizedEmail,
            password,
        });
        if (error || !data.session?.access_token) {
            res.status(401).json({ error: "Invalid email or password" });
            return;
        }
        const accessToken = data.session.access_token;
        // Exchange for our internal JWT
        const verification = await (0, supabase_1.verifySupabaseToken)(accessToken);
        if (!verification.valid) {
            res.status(401).json({ error: verification.error });
            return;
        }
        const { sub: supabaseUserId } = verification.payload;
        let user = await prisma_1.prisma.user.findFirst({
            where: {
                OR: [
                    { supabaseUserId },
                    { email: normalizedEmail },
                ],
            },
            include: { profile: true, settings: true },
        });
        if (!user) {
            // Create user in our DB if they don't exist
            const baseUsername = (normalizedEmail.split("@")[0]).replace(/[^a-zA-Z0-9_]/g, "").slice(0, 18) || "duelist";
            const suffix = Math.floor(1000 + Math.random() * 9000);
            user = await prisma_1.prisma.user.create({
                data: {
                    email: normalizedEmail,
                    supabaseUserId,
                    provider: "SUPABASE",
                    profile: {
                        create: {
                            username: `${baseUsername}_${suffix}`,
                            country: "US",
                        },
                    },
                    settings: { create: {} },
                },
                include: { profile: true, settings: true },
            });
        }
        else if (!user.supabaseUserId) {
            user = await prisma_1.prisma.user.update({
                where: { id: user.id },
                data: { supabaseUserId },
                include: { profile: true, settings: true },
            });
        }
        const isAdminEmail = normalizedEmail === ADMIN_EMAIL;
        const token = (0, jwt_1.signToken)({ userId: user.id, email: user.email, isAdmin: isAdminEmail });
        res.json({
            token,
            user: {
                id: user.id,
                email: user.email,
                profile: { ...user.profile, isAdmin: isAdminEmail },
                settings: user.settings,
            },
        });
    }
    catch (err) {
        console.error("Supabase signin error:", err);
        res.status(401).json({ error: "Authentication failed" });
    }
});
