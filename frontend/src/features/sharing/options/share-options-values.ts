import { z } from "zod";
import { newPasswordSchema } from "@/features/account/schemas";
import { toLocalInput } from "@/lib/local-input";

/** What people share. Each kind supports other options. */
export type ShareKind =
    "link" | "text" | "secret" | "file" | "note" | "collection";

const HOUR = 60 * 60 * 1000;
const DAY = 24 * HOUR;

/** How long the link works, in milliseconds. */
const LIFETIMES = {
    "1 hour": HOUR,
    "1 day": DAY,
    "7 days": 7 * DAY,
    "30 days": 30 * DAY,
};

const endChoices = [
    "always",
    "1 hour",
    "1 day",
    "7 days",
    "30 days",
    "own date",
] as const;

export type EndChoice = (typeof endChoices)[number];

const endSchema = z
    .object({
        choice: z.enum(endChoices),
        /** In the time of the user, such as "2027-01-31T18:30". Only for an own date. */
        date: z.string(),
    })
    .refine(({ choice, date }) => choice !== "own date" || date !== "", {
        error: "Choose a day and a time.",
        path: ["date"],
    });

const startSchema = z
    .object({
        choice: z.enum(["now", "own date"]),
        /** In the time of the user, such as "2027-01-31T18:30". Only for an own date. */
        date: z.string(),
    })
    .refine(({ choice, date }) => choice === "now" || date !== "", {
        error: "Choose a day and a time.",
        path: ["date"],
    });

/**
 * The options in a form. Spread them into the schema of the form, so all of them are next to its own
 * fields. An empty field means that the user did not choose this option.
 */
export const shareOptionsShape = {
    name: z
        .string()
        .trim()
        .toLowerCase()
        // From a space at the end.
        .overwrite((name) => name.replace(/-+$/, ""))
        .regex(
            /^([a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?)?$/,
            "Use 1 to 50 letters, numbers, - or _. Start and end with a letter or number.",
        ),
    start: startSchema,
    end: endSchema,
    password: z.string().superRefine((typed, context) => {
        const problem = typed && newPasswordSchema.safeParse(typed).error;

        if (problem) {
            context.addIssue(problem.issues[0].message);
        }
    }),
    /** Only when something has a password already. */
    removesPassword: z.boolean(),
    maxOpens: z
        .string()
        .trim()
        .refine(
            (typed) =>
                typed === "" ||
                (/^\d+$/.test(typed) &&
                    Number(typed) >= 1 &&
                    Number(typed) <= 1_000_000),
            "Enter a number between 1 and 1,000,000.",
        ),
};

/** For a form that has only the options. */
export const shareOptionsSchema = z.object(shareOptionsShape);

export type ShareOptionsValues = z.infer<typeof shareOptionsSchema>;

/** The codes of the backend that belong to an option, for "showServerError". */
export const shareOptionErrors = {
    SHARE_NAME_TAKEN: "name",
    INVALID_OPENING_DATE: "start.date",
    INVALID_END_DATE: "end.date",
    INVALID_SECRET_END_DATE: "end.date",
    INVALID_OPEN_LIMIT: "maxOpens",
} as const;

export const noShareOptions: ShareOptionsValues = {
    name: "",
    start: { choice: "now", date: "" },
    end: { choice: "always", date: "" },
    password: "",
    removesPassword: false,
    maxOpens: "",
};

/** For something new. Has only the options that the user chose. */
export function toNewRules(values: ShareOptionsValues) {
    return {
        name: values.name || undefined,
        opensAt: toStartDate(values.start) ?? undefined,
        expiresAt: toEndDate(values.end) ?? undefined,
        password: values.password || undefined,
        maxOpens: toLimit(values.maxOpens) ?? undefined,
    };
}

/** The options that something has now. */
export type SavedRules = {
    name: string | null;
    opensAt: string | null;
    expiresAt: string | null;
    maxOpens: number | null;
};

export function toShareOptions(saved: SavedRules): ShareOptionsValues {
    return {
        ...noShareOptions,
        name: saved.name ?? "",
        start: saved.opensAt
            ? { choice: "own date", date: toLocalInput(saved.opensAt) }
            : noShareOptions.start,
        end: saved.expiresAt
            ? { choice: "own date", date: toLocalInput(saved.expiresAt) }
            : noShareOptions.end,
        maxOpens: saved.maxOpens?.toString() ?? "",
    };
}

/**
 * Only what the user changed. The backend keeps the rest, and null removes a rule. A date that is
 * already over would be an error, so it must not go back when the user changes only the name.
 */
export function toChangedRules(values: ShareOptionsValues, saved: SavedRules) {
    const before = toShareOptions(saved);
    const hasNewStart = isOther(values.start, before.start);
    const hasNewEnd = isOther(values.end, before.end);

    return {
        name: values.name === before.name ? undefined : values.name || null,
        opensAt: hasNewStart ? toStartDate(values.start) : undefined,
        expiresAt: hasNewEnd ? toEndDate(values.end) : undefined,
        password: values.removesPassword ? null : values.password || undefined,
        maxOpens:
            values.maxOpens === before.maxOpens
                ? undefined
                : toLimit(values.maxOpens),
    };
}

type Moment = { choice: string; date: string };

const isOther = (now: Moment, before: Moment) =>
    now.choice !== before.choice || now.date !== before.date;

const toStartDate = ({ choice, date }: ShareOptionsValues["start"]) =>
    choice === "now" ? null : new Date(date).toISOString();

function toEndDate({ choice, date }: ShareOptionsValues["end"]) {
    switch (choice) {
        case "always":
            return null;

        case "own date":
            return new Date(date).toISOString();

        default:
            return new Date(Date.now() + LIFETIMES[choice]).toISOString();
    }
}

function toLimit(typed: string) {
    return typed === "" ? null : Number(typed);
}
