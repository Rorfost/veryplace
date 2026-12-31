import { z } from "zod";
import {
    noShareOptions,
    shareOptionsShape,
    toNewRules,
} from "../options/share-options-values";
import type { SharedText } from "./queries";

const MAX_CONTENT = 100_000;

/** For a text that exists. The share box changes its options. */
export const textFieldsSchema = z.object({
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
});

export type TextFieldsValues = z.infer<typeof textFieldsSchema>;

export const textSchema = z.object({
    ...textFieldsSchema.shape,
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

export function toTextValues(text: SharedText): TextFieldsValues {
    return {
        content: text.content,
        title: text.title ?? "",
        format: text.format,
    };
}

/** Only what the user changed. */
export function toTextChanges(
    { content, title, format }: TextFieldsValues,
    text: SharedText,
) {
    return {
        content: content === text.content ? undefined : content,
        title: title === (text.title ?? "") ? undefined : title || null,
        format: format === text.format ? undefined : format,
    };
}
