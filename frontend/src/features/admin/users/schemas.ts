import { z } from "zod";
import { passwordSchema } from "@/features/account/schemas";
import type { UserAction } from "./queries";

/** The ones that hurt a user the most. */
export const needsPassword = (action: UserAction) =>
    action === "BLOCK" || isDeletion(action);

/** The history must say why, because later nobody can look at the account anymore. */
export const isDeletion = (action: UserAction) =>
    action === "DELETE" || action === "DELETE_FOR_GOOD";

const values = z.object({
    /** Null until the admin chooses one. */
    reason: z.enum(["SPAM", "PHISHING", "HARMFUL", "OTHER"]).nullable(),
    username: z.string(),
    note: z.string().trim().max(1000, "Use at most 1,000 characters."),
    currentPassword: z.string(),
});

export type UserActionValues = z.infer<typeof values>;

/** The backend checks the same again. */
export function userActionSchema(action: UserAction) {
    return values.superRefine(({ reason, note, currentPassword }, context) => {
        const isUnclear = action === "BLOCK" && reason === "OTHER";

        if (action === "BLOCK" && reason === null) {
            context.addIssue({
                code: "custom",
                path: ["reason"],
                message: "Choose a reason.",
            });
        }

        if (note === "" && (isDeletion(action) || isUnclear)) {
            context.addIssue({
                code: "custom",
                path: ["note"],
                message: "Write a few words, so you still know it later.",
            });
        }

        const password = passwordSchema.safeParse(currentPassword);

        if (needsPassword(action) && !password.success) {
            context.addIssue({
                code: "custom",
                path: ["currentPassword"],
                message: password.error.issues[0].message,
            });
        }
    });
}
