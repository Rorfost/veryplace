import { z } from "zod";
import { toTyped } from "../link-looks";
import type { ProfileLink } from "../queries";

/** The same limits as in the backend. */
export const MAX_ABOUT = 300;
export const MAX_LINKS = 10;
export const MAX_LABEL = 40;
export const MAX_ADDRESS = 500;

export const aboutSchema = z.object({
    about: z.string().trim().max(MAX_ABOUT),
});

export type AboutValues = z.infer<typeof aboutSchema>;

export const linksSchema = z.object({
    links: z
        .array(
            z.object({
                url: z
                    .string()
                    .trim()
                    .min(1, "Enter an address, or take this link away.")
                    .refine(
                        (typed) => toUrl(typed) !== null,
                        "Enter a website or an email address.",
                    ),
                label: z.string().trim().max(MAX_LABEL),
            }),
        )
        .max(MAX_LINKS),
});

export type LinksValues = z.infer<typeof linksSchema>;

export const toFormLinks = (links: ProfileLink[]) =>
    links.map(({ url, label }) => ({ url: toTyped(url), label: label ?? "" }));

/** What the backend makes of it, or null when nobody could open it. The backend checks it again. */
export function toUrl(typed: string) {
    const address = typed.trim().replace(/^mailto:/, "");

    if (/^[^\s@/:]+@[^\s@/:]+\.[^\s@/:]+$/.test(address)) {
        return `mailto:${address}`;
    }

    const url = URL.parse(
        /^https?:\/\//i.test(address) ? address : `https://${address}`,
    );

    return url?.hostname.includes(".") ? url.href : null;
}

/** Leaves out what is not finished yet. */
export function toPreviewLinks(links: LinksValues["links"]): ProfileLink[] {
    return links.flatMap(({ url: typed, label }) => {
        const url = toUrl(typed);

        return url ? [{ url, label: label.trim() || null }] : [];
    });
}
