import { useSearchParams } from "next/navigation";
import { openChoices } from "@/lib/screen-places";
import { type FolderKind, type GroupKind, groupKinds } from "./group-kinds";
import { useGroups } from "./group-queries";

/** Which things a list shows. An empty part does not matter. */
export type GroupFilter = { folderId?: string; tagId?: string };

/** It is in the address, so it is still there after a reload. */
export function useGroupFilter(folders: FolderKind): GroupFilter {
    return {
        folderId: useChosenGroup(folders),
        tagId: useChosenGroup("tag"),
    };
}

/** The folder or the tag in the address, such as "?tag=1". */
export function useChosenGroup(kind: GroupKind) {
    const id = useSearchParams().get(groupKinds[kind].word);
    const groups = useGroups(kind);

    // Another device may have deleted it.
    const isGone = groups.data?.every((group) => group.id !== id);

    return id && !isGone ? id : undefined;
}

export const openGroupFilter = ({ folderId, tagId }: GroupFilter) =>
    openChoices({ folder: folderId, tag: tagId });
