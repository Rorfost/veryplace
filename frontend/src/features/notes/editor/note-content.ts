import type { JSONContent } from "@tiptap/react";

/** The text of a note with its format, as the editor makes it. */
export type NoteContent = JSONContent;

export const emptyContent: NoteContent = {
    type: "doc",
    content: [{ type: "paragraph" }],
};

/** Only the words, with each paragraph on its own line. The backend does the same for its lists. */
export function plainTextOf(content: NoteContent) {
    return collectText(content).trim();
}

function collectText({ type, text, content }: NoteContent): string {
    if (text !== undefined) {
        return text;
    }

    const inside = content?.map(collectText).join("") ?? "";

    return endsLine.has(type ?? "") ? `${inside}\n` : inside;
}

const endsLine = new Set(["paragraph", "heading", "codeBlock", "hardBreak"]);
