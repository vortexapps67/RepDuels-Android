import { z } from "zod";
export declare const RegisterSchema: z.ZodObject<{
    email: z.ZodString;
    password: z.ZodString;
    username: z.ZodString;
    country: z.ZodDefault<z.ZodString>;
}, "strip", z.ZodTypeAny, {
    email: string;
    password: string;
    username: string;
    country: string;
}, {
    email: string;
    password: string;
    username: string;
    country?: string | undefined;
}>;
export declare const LoginSchema: z.ZodObject<{
    email: z.ZodString;
    password: z.ZodString;
}, "strip", z.ZodTypeAny, {
    email: string;
    password: string;
}, {
    email: string;
    password: string;
}>;
export declare const UpdateProfileSchema: z.ZodObject<{
    username: z.ZodOptional<z.ZodString>;
    country: z.ZodOptional<z.ZodString>;
    bio: z.ZodOptional<z.ZodString>;
    avatarUrl: z.ZodOptional<z.ZodNullable<z.ZodString>>;
}, "strip", z.ZodTypeAny, {
    username?: string | undefined;
    country?: string | undefined;
    bio?: string | undefined;
    avatarUrl?: string | null | undefined;
}, {
    username?: string | undefined;
    country?: string | undefined;
    bio?: string | undefined;
    avatarUrl?: string | null | undefined;
}>;
export declare const UpdateSettingsSchema: z.ZodObject<{
    soundEnabled: z.ZodOptional<z.ZodBoolean>;
    notificationsEnabled: z.ZodOptional<z.ZodBoolean>;
    publicProfile: z.ZodOptional<z.ZodBoolean>;
    preferredDuration: z.ZodOptional<z.ZodNumber>;
    theme: z.ZodOptional<z.ZodEnum<["dark-crimson", "obsidian"]>>;
}, "strip", z.ZodTypeAny, {
    soundEnabled?: boolean | undefined;
    notificationsEnabled?: boolean | undefined;
    publicProfile?: boolean | undefined;
    preferredDuration?: number | undefined;
    theme?: "dark-crimson" | "obsidian" | undefined;
}, {
    soundEnabled?: boolean | undefined;
    notificationsEnabled?: boolean | undefined;
    publicProfile?: boolean | undefined;
    preferredDuration?: number | undefined;
    theme?: "dark-crimson" | "obsidian" | undefined;
}>;
export declare const RepSubmissionSchema: z.ZodObject<{
    matchId: z.ZodString;
    repNumber: z.ZodNumber;
    timestampMs: z.ZodNumber;
    durationMs: z.ZodNumber;
    minElbowAngle: z.ZodNumber;
    maxElbowAngle: z.ZodNumber;
    avgVisibility: z.ZodNumber;
    alignmentScore: z.ZodNumber;
    stateSequence: z.ZodArray<z.ZodEnum<["UP_POSITION", "DESCENDING", "BOTTOM_POSITION", "ASCENDING", "REP_COMPLETED"]>, "many">;
}, "strip", z.ZodTypeAny, {
    matchId: string;
    repNumber: number;
    timestampMs: number;
    durationMs: number;
    minElbowAngle: number;
    maxElbowAngle: number;
    avgVisibility: number;
    alignmentScore: number;
    stateSequence: ("UP_POSITION" | "DESCENDING" | "BOTTOM_POSITION" | "ASCENDING" | "REP_COMPLETED")[];
}, {
    matchId: string;
    repNumber: number;
    timestampMs: number;
    durationMs: number;
    minElbowAngle: number;
    maxElbowAngle: number;
    avgVisibility: number;
    alignmentScore: number;
    stateSequence: ("UP_POSITION" | "DESCENDING" | "BOTTOM_POSITION" | "ASCENDING" | "REP_COMPLETED")[];
}>;
export declare const ReportUserSchema: z.ZodObject<{
    reportedUserId: z.ZodString;
    matchId: z.ZodOptional<z.ZodString>;
    reason: z.ZodEnum<["CHEATING", "ABUSE", "INAPPROPRIATE_VIDEO", "OTHER"]>;
    details: z.ZodOptional<z.ZodString>;
}, "strip", z.ZodTypeAny, {
    reportedUserId: string;
    reason: "CHEATING" | "ABUSE" | "INAPPROPRIATE_VIDEO" | "OTHER";
    matchId?: string | undefined;
    details?: string | undefined;
}, {
    reportedUserId: string;
    reason: "CHEATING" | "ABUSE" | "INAPPROPRIATE_VIDEO" | "OTHER";
    matchId?: string | undefined;
    details?: string | undefined;
}>;
export declare const SupabaseExchangeSchema: z.ZodObject<{
    accessToken: z.ZodString;
}, "strip", z.ZodTypeAny, {
    accessToken: string;
}, {
    accessToken: string;
}>;
export declare const SupabaseSignupSchema: z.ZodObject<{
    email: z.ZodString;
    password: z.ZodString;
    username: z.ZodString;
    country: z.ZodDefault<z.ZodString>;
}, "strip", z.ZodTypeAny, {
    email: string;
    password: string;
    username: string;
    country: string;
}, {
    email: string;
    password: string;
    username: string;
    country?: string | undefined;
}>;
export declare const SupabaseSigninSchema: z.ZodObject<{
    email: z.ZodString;
    password: z.ZodString;
}, "strip", z.ZodTypeAny, {
    email: string;
    password: string;
}, {
    email: string;
    password: string;
}>;
