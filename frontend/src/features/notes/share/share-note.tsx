import { useState } from "react";
import { GlobeIcon, Share2Icon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { OpensDetails } from "@/features/sharing/analytics/opens-section";
import { ShareBox } from "@/features/sharing/box/share-box";
import { ShareWindow } from "@/features/sharing/box/share-window";
import { withIds } from "@/lib/api-path";
import { plainTextOf } from "../editor/note-content";
import { describeNote } from "../list/describe-note";
import { type Note, noteKey } from "../queries";
import { useNoteSharing } from "./use-note-sharing";

/** The button in an open note. It always says if other people can read the note. */
export function ShareNote({ note }: { note: Note }) {
    const [isOpen, setIsOpen] = useState(false);
    const isShared = note.share?.status === "ACTIVE";

    return (
        <>
            <Button
                variant={isShared ? "secondary" : "ghost"}
                size="sm"
                aria-haspopup="dialog"
                onClick={() => setIsOpen(true)}
                className="mr-1"
            >
                {isShared ? (
                    <GlobeIcon aria-hidden="true" />
                ) : (
                    <Share2Icon aria-hidden="true" />
                )}
                {isShared ? "Shared" : "Share"}
            </Button>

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
        <ShareBox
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
        </ShareBox>
    );
}
