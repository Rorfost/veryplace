"use client";

import { useState } from "react";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useAccount } from "@/features/account/session/login-watcher";
import { canEdit } from "@/features/access/own-thing";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { type Note, type NoteGroups, useNote } from "../queries";
import { type Draft, findDraft } from "../saving/drafts";
import type { SaverStart } from "../saving/note-saver";
import { emptyText, textOf } from "../saving/note-text";
import { NoteEditor } from "./note-editor";
import { NoteToRead } from "./note-to-read";

type NotePaneProps = {
    noteId: string;
    /** True for a note that starts now. */
    isNew: boolean;
    /** The collection and the tag of a new note. */
    groups: NoteGroups;
    autoFocus: boolean;
    onWrite: () => void;
};

/** The open note: the text from VeryPlace, or a newer one that is only in this browser. */
export function NotePane({
    noteId,
    isNew,
    groups,
    autoFocus,
    onWrite,
}: NotePaneProps) {
    const { id: accountId } = useAccount();
    const [draft] = useState(() => findDraft(accountId, noteId));

    const isOnlyHere = isNew || draft?.version === null;
    const note = useNote(noteId, isOnlyHere);
    const start = findStart(draft, note.data, isOnlyHere, groups);

    if (note.data && !canEdit(note.data.access)) {
        // The owner can end the access while the note is open.
        return note.error?.code === "NOTE_NOT_FOUND" ? (
            <Problem note={note} />
        ) : (
            <NoteToRead note={note.data} />
        );
    }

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
        return <Problem note={note} />;
    }

    return <OpeningNote />;
}

function Problem({ note }: { note: ReturnType<typeof useNote> }) {
    return (
        note.error && (
            <div className="p-5 md:p-8">
                <ItemProblem
                    kind="note"
                    error={note.error}
                    loading={note.isFetching}
                    onTryAgain={() => note.refetch()}
                    listHref="/notes"
                />
            </div>
        )
    );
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
    groups: NoteGroups,
): SaverStart | undefined {
    // Also without a connection. The saver finds out if the note changed since then.
    if (draft) {
        const { title, content, version, groups } = draft;

        return { text: { title, content }, version, groups, isUnsent: true };
    }

    if (note) {
        return { text: textOf(note), version: note.version, isUnsent: false };
    }

    return isOnlyHere
        ? { text: emptyText, version: null, groups, isUnsent: false }
        : undefined;
}
