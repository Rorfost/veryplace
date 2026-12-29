import { useQueryClient } from "@tanstack/react-query";
import { useShareActions } from "@/features/sharing/box/use-share-actions";
import { withIds } from "@/lib/api-path";
import { reloadCollections } from "../mutations";
import { type Collection, collectionKey } from "../queries";

/** What the user can do with the link to a collection. */
export function useCollectionSharing(collectionId: string) {
    const queryClient = useQueryClient();

    return useShareActions(
        withIds("/collections/{collectionId}/share", { collectionId }),
        {
            onShare: (share) => {
                queryClient.setQueryData<Collection>(
                    collectionKey(collectionId),
                    (collection) => collection && { ...collection, share },
                );

                // Only with a link, the backend says which things visitors do not get.
                void reloadCollections(queryClient);
            },

            onError: ({ status, code }) => {
                // Another tab made or deleted the link, or VeryPlace blocked it.
                if (
                    code === "COLLECTION_ALREADY_SHARED" ||
                    status === 403 ||
                    status === 404
                ) {
                    void reloadCollections(queryClient);
                }
            },
        },
    );
}
