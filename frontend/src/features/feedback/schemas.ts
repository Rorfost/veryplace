import { z } from "zod";

const MAX_MESSAGE = 5_000;

export const feedbackSchema = z.object({
    kind: z.enum(["PROBLEM", "IDEA", "OTHER"]),
    message: z
        .string()
        .trim()
        .min(1, "Enter a message.")
        .refine((typed) => typed.length <= MAX_MESSAGE, {
            error: ({ input }) =>
                `Use at most 5,000 characters. You have ${String(input).length.toLocaleString("en")}.`,
        }),
});

export type FeedbackValues = z.infer<typeof feedbackSchema>;

export const emptyFeedback: FeedbackValues = { kind: "PROBLEM", message: "" };
