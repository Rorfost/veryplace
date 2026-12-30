import { DOMParser as NoteParser } from "@tiptap/pm/model";
import { getSchema } from "@tiptap/react";
import {
    type NoteContent,
    plainTextOf,
} from "@/features/notes/editor/note-content";
import { noteExtensions } from "@/features/notes/editor/note-extensions";
import { toNoteContent } from "@/features/one-box/things";
import { readMarkdown } from "./read-markdown";

export type FoundNote = {
    /** Always the same for the same note, so a second import does not save it again. */
    id: string;
    title?: string;
    content: NoteContent;
    /** The folder that had the file. */
    folder?: string;
};

/** The same limits as in the backend. */
const MAX_TITLE = 200;
const MAX_FOLDER = 80;

export const isNoteFile = (name: string) =>
    /\.(md|markdown|txt|html?)$/i.test(name);

/** Returns nothing for an empty file. */
export async function readNote(
    accountId: string,
    file: File,
    text: string,
): Promise<FoundNote | undefined> {
    const title = file.name
        .replace(/\.[^.]+$/, "")
        .trim()
        .slice(0, MAX_TITLE);
    const content = withoutSameHeading(toContent(file.name, text), title);

    if (!plainTextOf(content)) {
        return undefined;
    }

    // Such as "Recipes/Soups/Dal.md". Without a chosen folder, it is empty.
    const folder = file.webkitRelativePath.split("/").at(-2)?.trim();

    return {
        id: await toId([accountId, folder, file.name, text].join("\n")),
        title: title || undefined,
        content,
        folder: folder?.slice(0, MAX_FOLDER) || undefined,
    };
}

function toContent(name: string, text: string): NoteContent {
    if (/\.html?$/i.test(name)) {
        return readPage(text);
    }

    return /\.txt$/i.test(name)
        ? toNoteContent(text.trim())
        : readMarkdown(text);
}

/** Only the parts that a note can have. This runs no program and loads no picture. */
function readPage(page: string): NoteContent {
    const { body } = new DOMParser().parseFromString(page, "text/html");
    body.querySelectorAll("script, style, noscript, template").forEach((part) =>
        part.remove(),
    );

    return NoteParser.fromSchema(getSchema(noteExtensions))
        .parse(body)
        .toJSON();
}

/** Many apps write the title a second time into the text. */
function withoutSameHeading(content: NoteContent, title: string): NoteContent {
    const [first, ...others] = content.content ?? [];
    const isSame =
        first?.type === "heading" &&
        plainTextOf(first).toLowerCase() === title.toLowerCase();

    return isSame && others.length > 0
        ? { ...content, content: others }
        : content;
}

/** Makes an ID out of the whole note. */
async function toId(note: string) {
    const bytes = new Uint8Array(
        await crypto.subtle.digest("SHA-256", new TextEncoder().encode(note)),
    ).slice(0, 16);

    // Version 8 means that the ID has its own rule.
    bytes[6] = (bytes[6] & 0x0f) | 0x80;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;

    const hex = [...bytes].map((byte) => byte.toString(16).padStart(2, "0"));

    return [
        hex.slice(0, 4),
        hex.slice(4, 6),
        hex.slice(6, 8),
        hex.slice(8, 10),
        hex.slice(10),
    ]
        .map((part) => part.join(""))
        .join("-");
}
