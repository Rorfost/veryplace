import { useSearchParams } from "next/navigation";
import { openChoices } from "@/lib/screen-places";
import type { NoteFilter } from "../queries";
import type { GroupKind } from "./group-kinds";
import { useGroups } from "./group-queries";

/** Which notes the list shows. It is in the address, so it is still there after a reload. */
export function useNoteFilter(): NoteFilter {
    return {
        folderId: useChosenGroup("folder"),
        tagId: useChosenGroup("tag"),
    };
}

/** The folder or the tag in the address, such as "?tag=1". */
export function useChosenGroup(kind: GroupKind) {
    const id = useSearchParams().get(kind);
    const groups = useGroups(kind);

    // Another device may have deleted it.
    const isGone = groups.data?.every((group) => group.id !== id);

    return id && !isGone ? id : undefined;
}

export const openFilter = ({ folderId, tagId }: NoteFilter) =>
    openChoices({ folder: folderId, tag: tagId });
