"use client";

import { useState } from "react";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useAccount } from "@/features/account/session/login-watcher";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { type Note, useNote } from "../queries";
import { type Draft, findDraft } from "../saving/drafts";
import type { SaverStart } from "../saving/note-saver";
import { emptyText, textOf } from "../saving/note-text";
import { NoteEditor } from "./note-editor";

type NotePaneProps = {
    noteId: string;
    /** True for a note that starts now. */
    isNew: boolean;
    autoFocus: boolean;
    onWrite: () => void;
};

/** The open note: the text from VeryPlace, or a newer one that is only in this browser. */
export function NotePane({ noteId, isNew, autoFocus, onWrite }: NotePaneProps) {
    const { id: accountId } = useAccount();
    const [draft] = useState(() => findDraft(accountId, noteId));

    const isOnlyHere = isNew || draft?.version === null;
    const note = useNote(noteId, isOnlyHere);
    const start = findStart(draft, note.data, isOnlyHere);

    if (start) {
        return (
            <NoteEditor
                noteId={noteId}
                start={start}
                note={note.data}
                isGone={note.error?.code === "NOTE_NOT_FOUND"}
                autoFocus={autoFocus}
                onWrite={onWrite}
            />
        );
    }

    if (note.isError) {
        return (
            <div className="p-5 md:p-8">
                <ItemProblem
                    kind="note"
                    error={note.error}
                    loading={note.isFetching}
                    onTryAgain={() => note.refetch()}
                    listHref="/notes"
                />
            </div>
        );
    }

    return <OpeningNote />;
}

export function OpeningNote() {
    return (
        <LoadingIndicator className="m-auto animate-appear p-8 [animation-delay:0.3s] motion-reduce:[animation-duration:1ms]">
            Opening the note…
        </LoadingIndicator>
    );
}

function findStart(
    draft: Draft | undefined,
    note: Note | undefined,
    isOnlyHere: boolean,
): SaverStart | undefined {
    // Also without a connection. The saver finds out if the note changed since then.
    if (draft) {
        const { title, content, version } = draft;

        return { text: { title, content }, version, isUnsent: true };
    }

    if (note) {
        return { text: textOf(note), version: note.version, isUnsent: false };
    }

    return isOnlyHere
        ? { text: emptyText, version: null, isUnsent: false }
        : undefined;
}
