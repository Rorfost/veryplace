import { z } from "zod";
import {
    noShareOptions,
    shareOptionsShape,
    toChangedRules,
    toNewRules,
    toShareOptions,
} from "../options/share-options-values";
import type { SharedText } from "./queries";

const MAX_CONTENT = 100_000;

export const textSchema = z.object({
    // Without "trim", because spaces at the start mean something in code.
    content: z
        .string()
        .refine((typed) => typed.trim() !== "", "Enter a text.")
        .refine((typed) => typed.length <= MAX_CONTENT, {
            error: ({ input }) =>
                `Use at most 100,000 characters. You have ${String(input).length.toLocaleString("en")}.`,
        }),
    title: z.string().trim().max(100, "Use at most 100 characters."),
    format: z.enum(["PLAIN", "CODE"]),
    ...shareOptionsShape,
});

export type TextValues = z.infer<typeof textSchema>;

export const emptyText: TextValues = {
    content: "",
    title: "",
    format: "PLAIN",
    ...noShareOptions,
};

export function toNewText({ content, title, format, ...options }: TextValues) {
    return {
        content,
        title: title || undefined,
        format,
        ...toNewRules(options),
    };
}

export function toTextValues(text: SharedText): TextValues {
    return {
        content: text.content,
        title: text.title ?? "",
        format: text.format,
        ...toShareOptions(text),
    };
}

/** Only what the user changed. */
export function toTextChanges(
    { content, title, format, ...options }: TextValues,
    text: SharedText,
) {
    return {
        content: content === text.content ? undefined : content,
        title: title === (text.title ?? "") ? undefined : title || null,
        format: format === text.format ? undefined : format,
        ...toChangedRules(options, text),
    };
}
