import { EllipsisIcon, PinIcon, Trash2Icon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { useDeleteNote, usePinNote, useRestoreNote } from "../mutations";
import { openPlace } from "../notes-address";
import type { Note } from "../queries";
import type { NoteSaver } from "../saving/note-saver";

type NoteActionsProps = { note: Note; saver: NoteSaver };

/** What the user can do with a whole note. */
export function NoteActions({ note, saver }: NoteActionsProps) {
    const pin = usePinNote(note.id);
    const remove = useDeleteNote(note.id);
    const restore = useRestoreNote(note.id);

    function changePin() {
        pin.mutate(!note.pinned, { onError: showError });
    }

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
            onError: showError,
        });
    }

    async function undoDelete() {
        try {
            await restore.mutateAsync();
            openPlace(note.id);
        } catch (error) {
            showError(error as Error);
        }
    }

    return (
        <>
            <Button
                variant="ghost"
                size="icon"
                aria-label="Pin to the top"
                title="Pin to the top"
                aria-pressed={note.pinned}
                className="text-muted-foreground aria-pressed:text-soft-foreground pointer-fine:size-9"
                onClick={changePin}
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
                    <MenuItem onClick={deleteNote} disabled={remove.isPending}>
                        <Trash2Icon aria-hidden="true" />
                        Delete note
                    </MenuItem>
                </MenuContent>
            </Menu>
        </>
    );
}

const showError = ({ message }: Error) =>
    toast.add({
        type: "error",
        title: "That did not work",
        description: message,
    });
