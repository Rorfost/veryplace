import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { collectionKey } from "@/features/collections/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { COMMUNITY_KEY } from "../queries";

export type Publication = ApiAnswer<
    "get",
    "/collections/{collectionId}/publication"
>;

const addressOf = (collectionId: string) =>
    withIds("/collections/{collectionId}/publication", { collectionId });

/** It belongs to the collection, because a change of its link can open or close it for everybody. */
const publicationKey = (collectionId: string) => [
    ...collectionKey(collectionId),
    "publication",
];

/** If everybody finds the collection of the user, and what is missing for that. */
export const usePublication = (collectionId: string) =>
    useQuery<Publication, ApiError>({
        queryKey: publicationKey(collectionId),
        queryFn: ({ signal }) => api.get(addressOf(collectionId), { signal }),
    });

export function usePublish(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<Publication, ApiError, boolean>({
        mutationFn: (isPublished) =>
            isPublished
                ? api.put(addressOf(collectionId))
                : api.delete(addressOf(collectionId)),
        onSuccess: (publication) => {
            queryClient.setQueryData(publicationKey(collectionId), publication);
            void queryClient.invalidateQueries({ queryKey: COMMUNITY_KEY });
        },
    });
}
