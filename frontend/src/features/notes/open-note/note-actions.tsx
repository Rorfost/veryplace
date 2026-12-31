import { useState } from "react";
import { EllipsisIcon, HistoryIcon, PinIcon, Trash2Icon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { useChangeNote, useDeleteNote, useRestoreNote } from "../mutations";
import { openPlace } from "../notes-address";
import type { Note } from "../queries";
import type { NoteSaver } from "../saving/note-saver";
import { ShareNote } from "../share/share-note";
import { OldVersions } from "../versions/old-versions";
import { showProblem } from "@/components/show-problem";

type NoteActionsProps = { note: Note; saver: NoteSaver };

/** What the user can do with a whole note. */
export function NoteActions({ note, saver }: NoteActionsProps) {
    const change = useChangeNote(note.id);
    const remove = useDeleteNote(note.id);
    const restore = useRestoreNote(note.id);
    const [isHistoryOpen, setIsHistoryOpen] = useState(false);

    async function deleteNote() {
        // So "Undo" also brings back the last words.
        await saver.saveNow();

        remove.mutate(undefined, {
            onSuccess: () => {
                saver.stop();
                openPlace(undefined, { replace: true });

                toast.add({
                    type: "success",
                    title: "Note deleted",
                    actionProps: { children: "Undo", onClick: undoDelete },
                });
            },
            onError: showProblem,
        });
    }

    async function undoDelete() {
        try {
            await restore.mutateAsync();
            openPlace(note.id);
        } catch (error) {
            showProblem(error as Error);
        }
    }

    return (
        <>
            <ShareNote note={note} />

            <Button
                variant="ghost"
                size="icon"
                aria-label="Pin to the top"
                title="Pin to the top"
                aria-pressed={note.pinned}
                className="text-muted-foreground aria-pressed:text-soft-foreground pointer-fine:size-9"
                onClick={() => change.mutate({ pinned: !note.pinned })}
            >
                <PinIcon
                    aria-hidden="true"
                    className={cn(note.pinned && "fill-current")}
                />
            </Button>

            <Menu>
                <MenuTrigger
                    aria-label="More"
                    title="More"
                    render={
                        <Button
                            variant="ghost"
                            size="icon"
                            className="text-muted-foreground pointer-fine:size-9"
                        />
                    }
                >
                    <EllipsisIcon aria-hidden="true" />
                </MenuTrigger>

                <MenuContent align="end">
                    <MenuItem onClick={() => setIsHistoryOpen(true)}>
                        <HistoryIcon aria-hidden="true" />
                        Old versions
                    </MenuItem>
                    <MenuItem onClick={deleteNote} disabled={remove.isPending}>
                        <Trash2Icon aria-hidden="true" />
                        Delete note
                    </MenuItem>
                </MenuContent>
            </Menu>

            <OldVersions
                noteId={note.id}
                saver={saver}
                isOpen={isHistoryOpen}
                onClose={() => setIsHistoryOpen(false)}
            />
        </>
    );
}
