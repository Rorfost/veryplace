import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
    sharedCollectionKey,
    withVisit,
} from "@/features/sharing/visitor/collection/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import type { CollectionPlace } from "../collection-place";
import { collectionKey } from "../queries";

/** Follows a collection, or stops it. */
export function sendFollow(
    place: CollectionPlace,
    follows: boolean,
): Promise<void> {
    if ("visitKey" in place) {
        const options = { headers: withVisit(place.visitKey) };

        return follows
            ? api.put("/shared-collection/follow", undefined, options)
            : api.delete("/shared-collection/follow", options);
    }

    const path = withIds("/collections/{collectionId}/follow", place);

    return follows ? api.put(path) : api.delete(path);
}

export const keyOfPlace = (place: CollectionPlace) =>
    "visitKey" in place
        ? sharedCollectionKey(place.visitKey)
        : collectionKey(place.collectionId);

export function useFollow(place: CollectionPlace) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, boolean>({
        mutationFn: (follows) => sendFollow(place, follows),
        onSuccess: () =>
            queryClient.invalidateQueries({ queryKey: keyOfPlace(place) }),
    });
}
