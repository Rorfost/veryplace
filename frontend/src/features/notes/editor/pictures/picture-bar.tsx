"use client";

import { useState } from "react";
import { type Editor, useEditorState } from "@tiptap/react";
import { PencilIcon, Trash2Icon } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
    Dialog,
    DialogContent,
    DialogDescription,
    DialogFooter,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";

/** The same limit as in the backend. */
const MAX_DESCRIPTION = 300;

/** Describes or removes the chosen picture, just below it. Put it into "EditorText". */
export function PictureBar({ editor }: { editor: Editor }) {
    const [isDescribing, setIsDescribing] = useState(false);
    const picture = useEditorState({
        editor,
        selector: ({ editor }) => findPicture(editor),
    });

    return (
        <>
            {picture && (
                <div
                    role="group"
                    aria-label="Picture"
                    style={{ top: picture.bottom }}
                    className="absolute left-0 z-10 mt-2 flex w-fit cursor-default items-center rounded-xl border bg-popover p-1 text-popover-foreground shadow-overlay motion-safe:animate-appear"
                >
                    <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => setIsDescribing(true)}
                    >
                        <PencilIcon aria-hidden="true" />
                        {picture.alt ? "Change description" : "Describe it"}
                    </Button>
                    <Button
                        variant="ghost"
                        size="icon-sm"
                        aria-label="Remove the picture"
                        title="Remove the picture"
                        onClick={() =>
                            editor.chain().focus().deleteSelection().run()
                        }
                    >
                        <Trash2Icon aria-hidden="true" />
                    </Button>
                </div>
            )}

            <Dialog open={isDescribing} onOpenChange={setIsDescribing}>
                <DialogContent finalFocus={() => editor.view.dom}>
                    <DescriptionForm
                        editor={editor}
                        onClose={() => setIsDescribing(false)}
                    />
                </DialogContent>
            </Dialog>
        </>
    );
}

type DescriptionFormProps = { editor: Editor; onClose: () => void };

function DescriptionForm({ editor, onClose }: DescriptionFormProps) {
    const [text, setText] = useState<string>(
        () => editor.getAttributes("picture").alt ?? "",
    );

    function save(event: React.FormEvent) {
        event.preventDefault();
        editor
            .chain()
            .updateAttributes("picture", { alt: text.trim() || null })
            .run();
        onClose();
    }

    return (
        <form onSubmit={save} className="contents">
            <DialogHeader>
                <DialogTitle>What does the picture show?</DialogTitle>
                <DialogDescription>
                    People who cannot see the picture hear these words. You also
                    find the note with them.
                </DialogDescription>
            </DialogHeader>

            <Field>
                <FieldLabel>Description</FieldLabel>
                <Input
                    value={text}
                    maxLength={MAX_DESCRIPTION}
                    autoComplete="off"
                    onChange={({ target }) => setText(target.value)}
                />
            </Field>

            <DialogFooter>
                <Button type="button" variant="outline" onClick={onClose}>
                    Cancel
                </Button>
                <Button type="submit">Save description</Button>
            </DialogFooter>
        </form>
    );
}

function findPicture(editor: Editor) {
    if (!editor.isEditable || !editor.isActive("picture")) {
        return null;
    }

    const { view, state } = editor;
    const element = view.nodeDOM(state.selection.from);

    if (!(element instanceof HTMLElement)) {
        return null;
    }

    return {
        alt: editor.getAttributes("picture").alt as string | null,
        bottom:
            element.getBoundingClientRect().bottom -
            view.dom.getBoundingClientRect().top,
    };
}
