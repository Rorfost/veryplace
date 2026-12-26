import { z } from "zod";
import {
    shareOptionsShape,
    toChangedRules,
    toNewRules,
    toShareOptions,
} from "../options/share-options-values";
import type { Link } from "./queries";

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
    LINK_TARGET_DANGEROUS: "targetUrl",
} as const;

export function toNewLink({ targetUrl, ...options }: LinkValues) {
    return { targetUrl, ...toNewRules(options) };
}

export function toLinkValues(link: Link): LinkValues {
    return { targetUrl: link.targetUrl, ...toShareOptions(link) };
}

/** Only what the user changed. */
export function toLinkChanges(
    { targetUrl, ...options }: LinkValues,
    link: Link,
) {
    return {
        targetUrl: targetUrl === link.targetUrl ? undefined : targetUrl,
        ...toChangedRules(options, link),
    };
}
