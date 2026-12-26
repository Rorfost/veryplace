import { z } from "zod";
import { shareOptionsShape, toNewRules } from "../options/share-options-values";

/** Only the backend knows which addresses are good, and it adds "https://" when it is missing. */
const targetUrlSchema = z.string().trim().min(1, "Enter a web address.");

export const linkSchema = z.object({
    targetUrl: targetUrlSchema,
    ...shareOptionsShape,
});

export type LinkValues = z.infer<typeof linkSchema>;

/** The codes of the backend that belong to the long address, for "showServerError". */
export const targetUrlErrors = {
    INVALID_LINK_TARGET: "targetUrl",
    LINK_TARGET_ON_VERYPLACE: "targetUrl",
    LINK_TARGET_TOO_LONG: "targetUrl",
} as const;

export function toNewLink({ targetUrl, ...options }: LinkValues) {
    return { targetUrl, ...toNewRules(options) };
}
