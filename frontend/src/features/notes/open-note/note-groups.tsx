import { FolderPicker } from "@/features/groups/folder-picker";
import { TagPicker } from "@/features/groups/tag-picker";
import { useChangeNote } from "../mutations";
import type { Note } from "../queries";

/** The folder and the tags of a note, below its title. */
export function NoteGroups({ note }: { note: Note }) {
    const change = useChangeNote(note.id);

    return (
        <>
            <FolderPicker
                kind="noteFolder"
                folderId={note.folderId}
                onChoose={(folderId) => change.mutate({ folderId })}
            />

            <TagPicker
                tagIds={note.tagIds}
                onChoose={(tagIds) => change.mutate({ tagIds })}
            />
        </>
    );
}
