import { type Editor, useEditor } from "@tiptap/react";
import type { NoteContent } from "./note-content";
import { noteExtensions } from "./note-extensions";

type TextEditorOptions = {
    content: NoteContent;
    onChange: (content: NoteContent) => void;
    autoFocus?: boolean;
};

/** So the cursor never hides below the tools, or behind the bar of a phone. */
const SPACE_AROUND_THE_CURSOR = { top: 140, right: 0, bottom: 110, left: 0 };

/**
 * The editor of a note, only for the browser. "EditorTools" and "EditorText" show it. "content"
 * matters only at the start, and "replaceText" changes it later.
 */
export function useTextEditor({
    content,
    onChange,
    autoFocus = false,
}: TextEditorOptions) {
    return useEditor({
        extensions: noteExtensions,
        content,
        onUpdate: ({ editor }) => onChange(editor.getJSON()),
        autofocus: autoFocus && "end",
        editorProps: {
            attributes: {
                class: "note-text",
                role: "textbox",
                "aria-multiline": "true",
                "aria-label": "Text of the note",
            },
            scrollMargin: SPACE_AROUND_THE_CURSOR,
            scrollThreshold: SPACE_AROUND_THE_CURSOR,
        },
        // Our own styles are in "note-text.css".
        injectCSS: false,
        // In Next.js, the editor waits by default, because most pages also run on the server.
        immediatelyRender: true,
    });
}

/** Shows a text from another device. "Undo" does not bring the old one back. */
export function replaceText(editor: Editor, content: NoteContent) {
    editor
        .chain()
        .setMeta("addToHistory", false)
        .setContent(content, { emitUpdate: false })
        .run();
}
