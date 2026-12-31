import { useEffect } from "react";
import { useSearchParams } from "next/navigation";
import { useCollection } from "@/features/collections/queries";
import { openChoices } from "@/lib/screen-places";
import { type GroupKind, groupKinds } from "./group-kinds";
import { useGroups } from "./group-queries";

/** Which things a list shows. An empty part does not matter. */
export type GroupFilter = { collectionId?: string; tagId?: string };

/** It is in the address, so it is still there after a reload. */
export function useGroupFilter(): GroupFilter {
    useOldFolder();

    return {
        collectionId: useChosenGroup("collection"),
        tagId: useChosenGroup("tag"),
    };
}

/** The collection or the tag in the address, such as "?tag=1". */
export function useChosenGroup(kind: GroupKind) {
    const id = useSearchParams().get(groupKinds[kind].word);
    const groups = useGroups(kind);

    // Another device may have deleted it.
    const isGone = groups.data?.every((group) => group.id !== id);

    return id && !isGone ? id : undefined;
}

export const openGroupFilter = (
    { collectionId, tagId }: GroupFilter,
    options?: { replace: boolean },
) => openChoices({ collection: collectionId, tag: tagId }, options);

/** An address from the time of folders, such as "?folder=1". The backend knows which collection it is now. */
function useOldFolder() {
    const choices = useSearchParams();
    const folderId = choices.get("folder") ?? undefined;
    const tagId = choices.get("tag") ?? undefined;
    const { data: collection, isError } = useCollection(folderId);

    useEffect(() => {
        if (folderId && (collection || isError)) {
            openGroupFilter(
                { collectionId: collection?.id, tagId },
                { replace: true },
            );
        }
    }, [folderId, tagId, collection, isError]);
}
