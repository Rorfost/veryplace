"use client";

import { type Editor, EditorContent, useEditorState } from "@tiptap/react";
import { cn } from "cn";

type EditorTextProps = {
    editor: Editor;
    placeholder: string;
    /** Opens the window for a link with Ctrl+K. */
    onEditLink: () => void;
    className?: string;
    /** What floats above the text, such as "LinkBar". */
    children?: React.ReactNode;
};

/** The text itself. */
export function EditorText({
    editor,
    placeholder,
    onEditLink,
    className,
    children,
}: EditorTextProps) {
    const isEmpty = useEditorState({
        editor,
        selector: ({ editor }) => editor.isEmpty,
    });

    /** A click below the last line works too, also when nobody can write in it, such as a line. */
    function writeAtTheEnd(event: React.MouseEvent) {
        if (event.target !== event.currentTarget || !editor.isEditable) {
            return;
        }

        const { doc } = editor.state;
        const canContinue = doc.lastChild?.type.name === "paragraph";
        const chain = editor.chain();

        if (!canContinue) {
            chain.insertContentAt(doc.content.size, { type: "paragraph" });
        }

        chain.focus("end").run();
    }

    return (
        <div
            // Only a help for the mouse. With a keyboard, the text is easy to reach.
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) {
                    event.preventDefault();
                }
            }}
            onClick={writeAtTheEnd}
            onKeyDown={(event) => {
                if (
                    (event.ctrlKey || event.metaKey) &&
                    event.key.toLowerCase() === "k"
                ) {
                    event.preventDefault();
                    onEditLink();
                }
            }}
            className={cn("relative cursor-text", className)}
        >
            {isEmpty && (
                <p
                    aria-hidden="true"
                    className="pointer-events-none absolute text-lg leading-[1.65] text-muted-foreground"
                >
                    {placeholder}
                </p>
            )}
            <EditorContent editor={editor} />
            {children}
        </div>
    );
}
