import { ThingCollections } from "@/features/collections/add-to-collection-button";
import { TagPicker } from "@/features/groups/tag-picker";
import { useChangeNote } from "../mutations";
import type { Note } from "../queries";

/** The collections and the tags of a note, below its title. */
export function NoteGroups({ note }: { note: Note }) {
    const change = useChangeNote(note.id);

    return (
        <>
            <ThingCollections thing={{ kind: "NOTE", id: note.id }} />

            <TagPicker
                tagIds={note.tagIds}
                onChoose={(tagIds) => change.mutate({ tagIds })}
            />
        </>
    );
}
