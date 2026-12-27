import { useSearchParams } from "next/navigation";
import type { NoteFilter } from "../queries";
import type { GroupKind } from "./group-kinds";
import { useGroups } from "./group-queries";

/** Which notes the list shows. It is in the address, so it is still there after a reload. */
export function useNoteFilter(): NoteFilter {
    return {
        folderId: useChosen("folder"),
        tagId: useChosen("tag"),
    };
}

function useChosen(kind: GroupKind) {
    const id = useSearchParams().get(kind);
    const groups = useGroups(kind);

    // Another device may have deleted it.
    const isGone = groups.data?.every((group) => group.id !== id);

    return id && !isGone ? id : undefined;
}

export function openFilter({ folderId, tagId }: NoteFilter) {
    const choices = new URLSearchParams();

    if (folderId) {
        choices.set("folder", folderId);
    }

    if (tagId) {
        choices.set("tag", tagId);
    }

    const { pathname } = window.location;

    window.history.pushState(
        null,
        "",
        choices.size > 0 ? `${pathname}?${choices}` : pathname,
    );
}
