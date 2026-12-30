import { type Editor, useEditor } from "@tiptap/react";
import type { NoteContent } from "./note-content";
import { noteExtensions } from "./note-extensions";
import { PictureNode } from "./pictures/picture-node";
import type { NotePictures } from "./pictures/use-note-pictures";
import { WaitingPictures } from "./pictures/waiting-pictures";

type TextEditorOptions = {
    content: NoteContent;
    onChange: (content: NoteContent) => void;
    /** Matters only at the start. Without it, nobody can add a picture. */
    pictures?: NotePictures;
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
    pictures,
    autoFocus = false,
}: TextEditorOptions) {
    const editor: Editor = useEditor({
        extensions: pictures
            ? [
                  ...noteExtensions.filter((part) => part !== PictureNode),
                  PictureNode.configure({ addressOf: pictures.addressOf }),
                  WaitingPictures,
              ]
            : noteExtensions,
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
            handlePaste: (view, { clipboardData }) =>
                addFrom(clipboardData, view.state.selection.to),
            handleDrop: (view, event, _, isFromThisText) => {
                const { clientX: left, clientY: top, dataTransfer } = event;
                const place = view.posAtCoords({ left, top });

                return (
                    !isFromThisText &&
                    addFrom(dataTransfer, place?.pos ?? view.state.selection.to)
                );
            },
        },
        // Our own styles are in "note-text.css".
        injectCSS: false,
        // In Next.js, the editor waits by default, because most pages also run on the server.
        immediatelyRender: true,
    });

    /** Returns false when there is no picture, so the editor takes the words. */
    function addFrom(data: DataTransfer | null, at: number) {
        const files = [...(data?.files ?? [])];
        // Some programs also send a picture of the copied words.
        const hasWords = data?.types.includes("text/plain") ?? false;

        if (!pictures || files.length === 0 || hasWords) {
            return false;
        }

        void pictures.add(editor, files, at);

        return true;
    }

    return editor;
}

/** Shows a text from another device. "Undo" does not bring the old one back. */
export function replaceText(editor: Editor, content: NoteContent) {
    editor
        .chain()
        .setMeta("addToHistory", false)
        .setContent(content, { emitUpdate: false })
        .run();
}
