"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.requireAuth = requireAuth;
exports.requireAdmin = requireAdmin;
const jwt_1 = require("../lib/jwt");
const supabase_1 = require("../lib/supabase");
const ADMIN_EMAIL = "akshanshsinha890@gmail.com";
/**
 * Accepts either our own JWT (issued by /api/auth/*) or a Supabase access
 * token from the web client. Both resolve to the local user id.
 */
async function requireAuth(req, res, next) {
    const authHeader = req.headers.authorization;
    if (!authHeader || !authHeader.startsWith("Bearer ")) {
        res.status(401).json({ error: "Authentication required" });
        return;
    }
    const token = authHeader.slice(7);
    // 1) Our own JWT
    try {
        const decoded = (0, jwt_1.verifyToken)(token);
        req.userId = decoded.userId;
        req.userEmail = decoded.email;
        req.isAdmin = decoded.isAdmin ?? false;
        next();
        return;
    }
    catch {
        // fall through to Supabase token
    }
    // 2) Supabase access token
    try {
        const resolved = await (0, supabase_1.resolveSupabaseUser)(token);
        if (resolved.valid) {
            req.userId = resolved.user.id;
            req.userEmail = resolved.user.email;
            req.isAdmin = resolved.user.email.toLowerCase() === ADMIN_EMAIL;
            next();
            return;
        }
    }
    catch {
        // fall through
    }
    res.status(401).json({ error: "Invalid or expired token" });
}
function requireAdmin(req, res, next) {
    if (!req.isAdmin) {
        res.status(403).json({ error: "Admin access required" });
        return;
    }
    next();
}
