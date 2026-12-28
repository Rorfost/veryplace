import { privateStorage } from "@/lib/private-storage";
import type { NoteGroups } from "../queries";
import type { NoteText } from "./note-text";

/** A text that VeryPlace does not have yet, for example because there was no connection. */
export type Draft = NoteText & {
    noteId: string;
    /** What the user saw while writing. Empty when the note is completely new. */
    version: number | null;
    /** Where a completely new note goes. */
    groups?: NoteGroups;
};

const nameOf = (accountId: string, noteId: string) =>
    `note:${accountId}:${noteId}`;

/** Returns false when the draft is gone as soon as the page closes. */
export function saveDraft(accountId: string, draft: Draft) {
    return privateStorage.write(
        nameOf(accountId, draft.noteId),
        JSON.stringify(draft),
    );
}

export function findDraft(accountId: string, noteId: string) {
    return readDraft(nameOf(accountId, noteId));
}

export function findDrafts(accountId: string) {
    return privateStorage
        .names()
        .filter((name) => name.startsWith(nameOf(accountId, "")))
        .map(readDraft)
        .filter((draft) => draft !== undefined);
}

export function deleteDraft(accountId: string, noteId: string) {
    privateStorage.remove(nameOf(accountId, noteId));
}

/** Somebody else used this browser, and the login ended without a logout. */
export function deleteDraftsOfOthers(accountId: string) {
    privateStorage
        .names()
        .filter((name) => name.startsWith("note:"))
        .filter((name) => !name.startsWith(nameOf(accountId, "")))
        .forEach(privateStorage.remove);
}

function readDraft(name: string) {
    const text = privateStorage.read(name);

    try {
        return text ? (JSON.parse(text) as Draft) : undefined;
    } catch {
        // Only a person can break it, for example with the tools of the browser.
        privateStorage.remove(name);
        return undefined;
    }
}
