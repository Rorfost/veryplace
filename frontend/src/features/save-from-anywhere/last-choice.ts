import { withStorage } from "@/lib/storage";

const nameOf = (accountId: string) => `veryplace-last-saved-in:${accountId}`;

/** The collection of the last time, so five websites about one topic take five clicks. */
export const findLastChoice = (accountId: string) =>
    withStorage((storage) => storage.getItem(nameOf(accountId))) ?? undefined;

export function keepLastChoice(accountId: string, collectionId?: string) {
    withStorage((storage) =>
        collectionId
            ? storage.setItem(nameOf(accountId), collectionId)
            : storage.removeItem(nameOf(accountId)),
    );
}
