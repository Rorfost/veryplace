import { useEffect, useState } from "react";
import { SaveStatus } from "@/components/save-status";
import { TitleInput } from "@/components/title-input";
import { toast } from "@/components/ui/toast";
import { useAccount } from "@/features/account/session/login-watcher";
import { isMine } from "@/features/access/own-thing";
import { SharedBy } from "@/features/access/shared-by";
import { BackInToolbar } from "@/features/collections/back-to-collection";
import { EditorText } from "../editor/editor-text";
import { EditorTools } from "../editor/editor-tools";
import { LinkBar } from "../editor/link-bar";
import { LinkDialog } from "../editor/link-dialog";
import { PictureBar } from "../editor/pictures/picture-bar";
import { useNotePictures } from "../editor/pictures/use-note-pictures";
import { replaceText, useTextEditor } from "../editor/use-text-editor";
import { useRestoreNote } from "../mutations";
import { openPlace, PlaceLink } from "../notes-address";
import type { Note } from "../queries";
import { saveDraft } from "../saving/drafts";
import type { SaverStart } from "../saving/note-saver";
import type { NoteText } from "../saving/note-text";
import { useNoteSaver } from "../saving/use-note-saver";
import { NoteActions } from "./note-actions";
import { NoteGroups } from "./note-groups";
import { NoteProblem } from "./note-problem";

type NoteEditorProps = {
    noteId: string;
    /** Matters only at the beginning. */
    start: SaverStart;
    /** What VeryPlace has. Empty for a new note until its first text is saved. */
    note?: Note;
    /** True when the note was there and is not anymore. */
    isGone: boolean;
    autoFocus: boolean;
    /** After each change. */
    onWrite: () => void;
};

/** Writes one note. Everything saves by itself. */
export function NoteEditor({
    noteId,
    start,
    note,
    isGone,
    autoFocus,
    onWrite,
}: NoteEditorProps) {
    const { id: accountId } = useAccount();
    const { saver, state, title } = useNoteSaver(noteId, start);
    const restore = useRestoreNote(noteId);
    const [isLinkOpen, setIsLinkOpen] = useState(false);

    const pictures = useNotePictures(noteId, saver);

    const editor = useTextEditor({
        content: start.text.content,
        onChange: (content) => write({ content }),
        pictures,
        autoFocus,
    });

    // Another device may have changed the note since the last look.
    useEffect(() => {
        if (note && saver.accept(note)) {
            replaceText(editor, note.content);
        }
    }, [editor, note, saver]);

    function write(change: Partial<NoteText>) {
        saver.write(change);
        onWrite();
    }

    function takeNewest(newest: Note) {
        saver.take(newest);
        replaceText(editor, newest.content);
    }

    function keepAsSecondNote() {
        const secondId = crypto.randomUUID();

        // The second note finds its text there, and saves it.
        saveDraft(accountId, {
            ...saver.text,
            noteId: secondId,
            version: null,
            groups: note && isMine(note.access) ? note : start.groups,
        });
        saver.stop();
        openPlace(secondId, { replace: isGone });

        toast.add({
            type: "success",
            title: "Your text is now a note of its own",
        });
    }

    async function bringBack() {
        try {
            const restored = await restore.mutateAsync();
            await saver.continueWith(restored);
        } catch {
            // It is not in the trash anymore, but the text is still here.
            keepAsSecondNote();
        }
    }

    function saveWithKeys(event: React.KeyboardEvent) {
        const isSaveKey = event.key.toLowerCase() === "s";

        if (isSaveKey && (event.ctrlKey || event.metaKey) && !event.altKey) {
            // Otherwise the browser wants to save the page as a file.
            event.preventDefault();
            void saver.saveNow();
        }
    }

    // A new note is always an own one.
    const isOthers = note !== undefined && !isMine(note.access);
    const editLink = () => setIsLinkOpen(true);
    const isFine = state.status === "saved" || state.status === "saving";

    return (
        <div
            onKeyDown={saveWithKeys}
            onBlur={() => void saver.saveNow()}
            className="@container flex flex-1 flex-col"
        >
            <div className="sticky top-0 z-20 flex flex-wrap items-center border-b bg-card px-2 @min-[50rem]:flex-nowrap @min-[50rem]:px-3 @min-[50rem]:py-1.5">
                <BackInToolbar PlaceLink={PlaceLink} isFromOthers={isOthers}>
                    Notes
                </BackInToolbar>

                <EditorTools
                    editor={editor}
                    onEditLink={editLink}
                    pictures={pictures}
                    className="order-last min-w-0 basis-full pb-1.5 @min-[50rem]:order-none @min-[50rem]:flex-1 @min-[50rem]:basis-0 @min-[50rem]:pb-0"
                />

                <div className="ml-auto flex min-h-11 min-w-px items-center">
                    {note && (
                        <>
                            {/* "NoteProblem" explains it when something is wrong. */}
                            <SaveStatus
                                status={isFine ? state.status : "not saved"}
                            />
                            {!isOthers && (
                                <NoteActions note={note} saver={saver} />
                            )}
                        </>
                    )}
                </div>
            </div>

            <div className="mx-auto flex w-full max-w-184 flex-1 flex-col px-5 pt-6 md:px-8 md:pt-8">
                <NoteProblem
                    state={isGone ? { status: "deleted" } : state}
                    isOthers={isOthers}
                    onUseNewest={() =>
                        state.status === "changed" && takeNewest(state.newest)
                    }
                    onKeepBoth={keepAsSecondNote}
                    onBringBack={bringBack}
                    isBringingBack={restore.isPending}
                />

                <TitleInput
                    value={title}
                    onChange={(title) => write({ title })}
                    onContinue={() => editor.commands.focus("start")}
                    className="text-2xl md:text-3xl"
                />

                {/* It keeps its place, so the text does not move after the first letters. */}
                <div className="mt-1 -ml-2.5 flex min-h-11 flex-wrap items-center gap-x-1 pointer-fine:min-h-9">
                    {note && !isOthers && <NoteGroups note={note} />}
                    {note && !note.isWrittenByMe && (
                        <span className="order-last ml-2.5 text-sm text-muted-foreground">
                            Last changed by{" "}
                            {note.writtenBy?.name ?? "somebody who left"}
                        </span>
                    )}
                    {note && isOthers && (
                        <div className="ml-2.5 text-sm">
                            <SharedBy
                                access={note.access}
                                thing={{
                                    kind: "NOTE",
                                    itemId: note.id,
                                    name: note.title || "Note",
                                }}
                            />
                        </div>
                    )}
                </div>

                <EditorText
                    editor={editor}
                    placeholder="Start writing…"
                    onEditLink={editLink}
                    className="mt-3 flex-1 pb-24"
                >
                    <LinkBar editor={editor} onEditLink={editLink} />
                    <PictureBar editor={editor} />
                </EditorText>
            </div>

            <LinkDialog
                editor={editor}
                isOpen={isLinkOpen}
                onClose={() => setIsLinkOpen(false)}
            />
        </div>
    );
}
