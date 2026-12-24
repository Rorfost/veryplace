import { z } from "zod";

/*
 * The same rules as in the backend, so most mistakes show without a request. The backend always
 * checks again.
 */

const MIN_PASSWORD_CHARACTERS = 6;

/** The backend cannot use more. Most letters need 1 byte, but Hindi letters need 3. */
const MAX_PASSWORD_BYTES = 72;

const nameSchema = z
    .string()
    .trim()
    .min(1, "Enter your name.")
    .max(100, "Use at most 100 characters.");

export const emailSchema = z
    .string()
    .trim()
    .max(254, "This email address is too long.")
    .regex(
        /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
        "Enter the full email address, such as asha@example.com.",
    );

export const newPasswordSchema = z
    .string()
    .refine((password) => [...password].length >= MIN_PASSWORD_CHARACTERS, {
        error: `Use at least ${MIN_PASSWORD_CHARACTERS} characters.`,
        abort: true,
    })
    .refine(
        (password) =>
            new TextEncoder().encode(password).length <= MAX_PASSWORD_BYTES,
        "This password is too long. Use a shorter one.",
    );

/** A password that the user already has. Its rules may have been different before. */
const passwordSchema = z
    .string()
    .min(1, "Enter your password.")
    .max(MAX_PASSWORD_BYTES, "This password is too long.");

export const loginSchema = z.object({
    email: emailSchema,
    password: passwordSchema,
    keepLoggedIn: z.boolean(),
});

export const signUpSchema = z.object({
    name: nameSchema,
    email: emailSchema,
    password: newPasswordSchema,
});

export const confirmEmailSchema = z.object({
    password: passwordSchema,
});

export const emailLinkSchema = z.object({
    email: emailSchema,
});

export const resetPasswordSchema = z.object({
    newPassword: newPasswordSchema,
});

export const profileSchema = z.object({
    name: nameSchema,
});

export type LoginValues = z.infer<typeof loginSchema>;
export type SignUpValues = z.infer<typeof signUpSchema>;
export type ConfirmEmailValues = z.infer<typeof confirmEmailSchema>;
export type EmailValues = z.infer<typeof emailLinkSchema>;
export type ResetPasswordValues = z.infer<typeof resetPasswordSchema>;
export type ProfileValues = z.infer<typeof profileSchema>;
