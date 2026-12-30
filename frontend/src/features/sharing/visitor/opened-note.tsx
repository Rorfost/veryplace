import { EditButton } from "@/features/access/join/edit-button";
import {
    type NoteContent,
    plainTextOf,
} from "@/features/notes/editor/note-content";
import { toLongDate } from "@/lib/long-date";
import { NoteReader } from "./note-reader";
import type { OpenedItem } from "./open-shared-item";
import { OpenedSheet } from "./opened-sheet";

type OpenedNoteProps = {
    note: NonNullable<OpenedItem["note"]>;
    /** Only when everybody with the link can edit the note. */
    editKey: string | null;
};

/** A note that somebody shared, with the format of its owner. */
export function OpenedNote({ note, editKey }: OpenedNoteProps) {
    // The backend checks each part of the text, so it is always the text of a note.
    const content: NoteContent = note.content;
    const text = plainTextOf(content);

    return (
        <OpenedSheet
            title={note.title ?? "Shared note"}
            content={text}
            copyLabel="Copy text"
            action={editKey && <EditButton visitKey={editKey} />}
        >
            <div className="flex flex-col gap-3">
                <div className="rounded-xl border bg-card p-5 sm:p-7">
                    {text === "" ? (
                        <p className="text-lg text-muted-foreground">
                            This note is empty.
                        </p>
                    ) : (
                        <NoteReader content={content} />
                    )}
                </div>

                <p className="text-muted-foreground">
                    Last changed on {toLongDate(note.changedAt)}
                </p>
            </div>
        </OpenedSheet>
    );
}
