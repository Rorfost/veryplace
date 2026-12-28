import { getSchema } from "@tiptap/react";
import { type NoteContent } from "./note-content";
import { noteExtensions } from "./note-extensions";

const schema = getSchema(noteExtensions);

/**
 * True when both look the same in the editor. The backend saves only the parts that it needs, so
 * the JSON of the same text can be different.
 */
export function isSameContent(one: NoteContent, other: NoteContent) {
    return schema.nodeFromJSON(one).eq(schema.nodeFromJSON(other));
}
