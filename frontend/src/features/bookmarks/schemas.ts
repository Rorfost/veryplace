import { z } from "zod";
import type { BookmarkChange } from "./mutations";
import type { Bookmark } from "./queries";

/** The same limits as in the backend. */
export const MAX_TITLE = 200;
export const MAX_DESCRIPTION = 1000;

/** Only the backend knows which addresses are good, and it adds "https://" when it is missing. */
export const bookmarkSchema = z.object({
    url: z.string().trim().min(1, "Enter a web address."),
    title: z.string().trim().max(MAX_TITLE),
    description: z.string().trim().max(MAX_DESCRIPTION),
    tagIds: z.array(z.string()),
});

export type BookmarkValues = z.infer<typeof bookmarkSchema>;

/** The codes of the backend that belong to the address, for "showServerError". */
export const urlErrors = {
    INVALID_BOOKMARK_ADDRESS: "url",
    BOOKMARK_ADDRESS_TOO_LONG: "url",
    BOOKMARK_EXISTS: "url",
} as const;

export const toBookmarkValues = (bookmark: Bookmark): BookmarkValues => ({
    url: bookmark.url,
    title: bookmark.title ?? "",
    description: bookmark.description ?? "",
    tagIds: bookmark.tagIds,
});

/** @param isOwner somebody else can change only the words, and not where the bookmark goes */
export const toBookmarkChange = (
    { url, tagIds, title, description }: BookmarkValues,
    isOwner: boolean,
): BookmarkChange => ({
    title: title || null,
    description: description || null,
    ...(isOwner && { url, tagIds }),
});
