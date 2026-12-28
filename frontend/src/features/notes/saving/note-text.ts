import { isSameContent } from "../editor/compare-content";
import {
    emptyContent,
    type NoteContent,
    plainTextOf,
} from "../editor/note-content";
import type { Note } from "../queries";

/** What the user writes. A note without a title has an empty one here. */
export type NoteText = { title: string; content: NoteContent };

export const emptyText: NoteText = { title: "", content: emptyContent };

export const textOf = ({ title, content }: Note): NoteText => ({
    title: title ?? "",
    content,
});

/** The backend saves a title on one line, and without spaces around it. */
export const toSavedTitle = (title: string) =>
    title.replace(/\s+/g, " ").trim() || null;

export function isSameText(one: NoteText, other: NoteText) {
    return (
        toSavedTitle(one.title) === toSavedTitle(other.title) &&
        isSameContent(one.content, other.content)
    );
}

/** True when there is nothing to save. A line or an empty checklist already counts as a text. */
export function isEmptyText({ title, content }: NoteText) {
    const hasOnlyEmptyLines =
        content.content?.every(({ type }) => type === "paragraph") ?? true;

    return !title.trim() && hasOnlyEmptyLines && !plainTextOf(content);
}
