import { useState } from "react";
import { useHasOpenLink } from "@/features/access/links/queries";
import { isOpenForPeople, useThingAccess } from "@/features/access/queries";
import { ShareButton } from "@/features/access/share-button";
import { ThingShareBox } from "@/features/access/thing-share-box";
import { OpensDetails } from "@/features/sharing/analytics/opens-section";
import { ShareWindow } from "@/features/sharing/box/share-window";
import { withIds } from "@/lib/api-path";
import { plainTextOf } from "../editor/note-content";
import { describeNote } from "../list/describe-note";
import { type Note, noteKey } from "../queries";
import { useNoteSharing } from "./use-note-sharing";

/** The button in an open note. It always says if other people can read the note. */
export function ShareNote({ note }: { note: Note }) {
    const [isOpen, setIsOpen] = useState(false);
    const thing = { kind: "NOTE" as const, itemId: note.id };
    const access = useThingAccess(thing);
    const hasLink = useHasOpenLink(thing, note.share);

    return (
        <>
            <ShareButton
                isInToolbar
                isShared={hasLink || isOpenForPeople(access.data)}
                hasLink={hasLink}
                onClick={() => setIsOpen(true)}
            />

            <ShareWindow
                name={nameOf(note)}
                isOpen={isOpen}
                onOpenChange={setIsOpen}
            >
                <NoteShareBox note={note} />
            </ShareWindow>
        </>
    );
}

const nameOf = ({ title, content }: Note) =>
    describeNote({ title, preview: plainTextOf(content) }).name;

function NoteShareBox({ note: { id: noteId, share } }: { note: Note }) {
    const actions = useNoteSharing(noteId);

    return (
        <ThingShareBox
            thing={{ kind: "NOTE", itemId: noteId }}
            kind="note"
            share={share}
            actions={actions}
            qrCodePath={withIds("/notes/{noteId}/qr-code", { noteId })}
        >
            {share && (
                <OpensDetails
                    kind="note"
                    item={share}
                    itemKey={noteKey(noteId)}
                    path={withIds("/notes/{noteId}/analytics", { noteId })}
                />
            )}
        </ThingShareBox>
    );
}
