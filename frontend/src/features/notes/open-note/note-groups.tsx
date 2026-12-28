import { FolderIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { GroupPicker } from "../groups/group-picker";
import { useGroups } from "../groups/group-queries";
import { quietButton, TagPicker } from "../groups/tag-picker";
import { useChangeNote } from "../mutations";
import type { Note } from "../queries";

/** The folder and the tags of a note, below its title. */
export function NoteGroups({ note }: { note: Note }) {
    const change = useChangeNote(note.id);
    const folders = useGroups("folder");

    // One that was deleted on another device is not in this list anymore.
    const folder = folders.data?.find(({ id }) => id === note.folderId);

    return (
        <>
            <GroupPicker
                kind="folder"
                none="No folder"
                chosen={folder ? [folder.id] : []}
                onChoose={([folderId = null]) => change.mutate({ folderId })}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={
                            folder
                                ? `Folder: ${folder.name}`
                                : "Move to a folder"
                        }
                        className={quietButton}
                    >
                        <FolderIcon aria-hidden="true" className="size-4" />
                        <span dir="auto" className="min-w-0 truncate">
                            {folder?.name ?? "Folder"}
                        </span>
                    </Button>
                }
            />

            <TagPicker
                tagIds={note.tagIds}
                onChoose={(tagIds) => change.mutate({ tagIds })}
            />
        </>
    );
}
