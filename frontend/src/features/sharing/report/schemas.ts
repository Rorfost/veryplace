import { z } from "zod";
import { emailSchema } from "@/features/account/schemas";
import { readPastedLink } from "./pasted-link";

const MAX_DETAILS = 2_000;

export const reportSchema = z
    .object({
        link: z
            .string()
            .refine(
                (typed) => readPastedLink(typed) !== null,
                "Enter a link from VeryPlace. We cannot turn off other links.",
            ),
        reason: z.enum(["SPAM", "PHISHING", "HARMFUL", "OTHER"], {
            error: "Choose what is wrong.",
        }),
        details: z
            .string()
            .trim()
            .refine((typed) => typed.length <= MAX_DETAILS, {
                error: ({ input }) =>
                    `Use at most 2,000 characters. You have ${String(input).length.toLocaleString("en")}.`,
            }),
        email: z
            .string()
            .trim()
            .refine(
                (typed) => !typed || emailSchema.safeParse(typed).success,
                "Enter the full email address, such as asha@example.com.",
            ),
    })
    .refine(({ reason, details }) => reason !== "OTHER" || details, {
        path: ["details"],
        error: "Write what is wrong.",
        // Together with the other errors, and not only when all of them are gone.
        when: () => true,
    });

export type ReportValues = z.infer<typeof reportSchema>;
