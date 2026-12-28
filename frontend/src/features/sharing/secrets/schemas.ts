import { z } from "zod";
import {
    noShareOptions,
    shareOptionsShape,
    toNewRules,
} from "../options/share-options-values";

const MAX_SECRET = 10_000;

export const secretSchema = z.object({
    // Without "trim", because a space can be a part of a password.
    secret: z
        .string()
        .refine((typed) => typed.trim() !== "", "Enter your secret.")
        .refine((typed) => typed.length <= MAX_SECRET, {
            error: ({ input }) =>
                `Use at most 10,000 characters. You have ${String(input).length.toLocaleString("en")}.`,
        }),
    label: z.string().trim().max(100, "Use at most 100 characters."),
    ...shareOptionsShape,
});

export type SecretValues = z.infer<typeof secretSchema>;

export const emptySecret: SecretValues = {
    secret: "",
    label: "",
    ...noShareOptions,
    end: { choice: "7 days", date: "" },
};

/** Without the secret, so it cannot go to our server by mistake. */
export function toNewSecret(
    encryptedText: string,
    { label, ...options }: Omit<SecretValues, "secret">,
) {
    const { expiresAt, password } = toNewRules(options);

    return { encryptedText, label: label || undefined, expiresAt, password };
}
