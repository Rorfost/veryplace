import { z } from "zod";
import { withoutScheme } from "@/lib/short-address";
import { shareOptionsShape } from "../options/share-options-values";

const MAX_CONTENT = 10_000;

/** The same words as in the forms for users. */
export const guestKinds = [
    { value: "LINK", label: "Short link" },
    { value: "PLAIN", label: "Text" },
    { value: "CODE", label: "Code" },
] as const;

export type GuestKind = (typeof guestKinds)[number]["value"];

/** Such as "example.com/page". The part after the last dot has letters, so "3.50" is a text. */
const WEB_ADDRESS = /^[^\s/@]+\.[^\s/.@\d]{2,}(:\d+)?([/?#]\S*)?$/;

/** One field takes a link and a text, so we find out what it is. The visitor can change it. */
export function recognizeKind(typed: string): GuestKind {
    const text = typed.trim();
    const isAddress = /^https?:\/\/\S+$/i.test(text) || WEB_ADDRESS.test(text);

    return isAddress ? "LINK" : "PLAIN";
}

export const guestShareSchema = z
    .object({
        /** A link or a text. */
        content: z
            .string()
            .refine(
                (typed) => typed.trim() !== "",
                "Paste a link or write a text.",
            ),
        /** Null as long as the visitor did not choose. */
        chosenKind: z.enum(["LINK", "PLAIN", "CODE"]).nullable(),
        name: shareOptionsShape.name,
    })
    .refine(
        (values) =>
            toKind(values) === "LINK" || values.content.length <= MAX_CONTENT,
        {
            path: ["content"],
            error: ({ input }) => {
                const { length } = (input as GuestShareValues).content;

                return `Without an account, a text can have 10,000 characters. Yours has ${length.toLocaleString("en")}.`;
            },
        },
    );

export type GuestShareValues = {
    content: string;
    chosenKind: GuestKind | null;
    name: string;
};

export const nothingToShare: GuestShareValues = {
    content: "",
    chosenKind: null,
    name: "",
};

export function toKind({
    content,
    chosenKind,
}: Pick<GuestShareValues, "content" | "chosenKind">) {
    return chosenKind ?? recognizeKind(content);
}

const LONGEST_LABEL = 100;

/** How the visitor finds it again in a list: the long address, or the first line of the text. */
export function toLabel(values: GuestShareValues) {
    const text = values.content.trim();

    const label =
        toKind(values) === "LINK"
            ? withoutScheme(text)
            : text.split("\n", 1)[0].trim();

    return label.length > LONGEST_LABEL
        ? `${label.slice(0, LONGEST_LABEL)}…`
        : label;
}

/** The codes of the backend that belong to an input, for "showServerError". */
export const guestShareErrors = {
    INVALID_LINK_TARGET: "content",
    LINK_TARGET_ON_VERYPLACE: "content",
    LINK_TARGET_TOO_LONG: "content",
    LINK_TARGET_DANGEROUS: "content",
    GUEST_NAME_TAKEN: "name",
} as const;
