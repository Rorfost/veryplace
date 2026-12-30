import { z } from "zod";
import { emailSchema } from "@/features/account/schemas";
import { readPastedLink } from "./pasted-link";

const MAX_DETAILS = 2_000;

const reportFields = z.object({
    link: z.string(),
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
            "Enter the full email address, such as raj@example.com.",
        ),
});

export type ReportValues = z.infer<typeof reportFields>;

const DETAILS_NEEDED = {
    path: ["details"],
    error: "Write what is wrong.",
    // Together with the other errors, and not only when all of them are gone.
    when: () => true,
};

export const linkReportSchema = reportFields
    .extend({
        link: z
            .string()
            .refine(
                (typed) => readPastedLink(typed) !== null,
                "Enter a link from VeryPlace. We cannot turn off other links.",
            ),
    })
    .refine(
        ({ reason, details }) => reason !== "OTHER" || details,
        DETAILS_NEEDED,
    );

/** Our team cannot see the thing, so only the words of the person say what is wrong. */
export const thingReportSchema = reportFields.refine(
    ({ details }) => details,
    DETAILS_NEEDED,
);
