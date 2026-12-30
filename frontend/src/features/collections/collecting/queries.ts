import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { reloadLinks } from "@/features/access/links/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer, BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { reloadCollections } from "../mutations";
import { COLLECTIONS_KEY } from "../queries";

export type Collecting = ApiAnswer<
    "get",
    "/collections/{collectionId}/collecting"
>;

export type CollectingRules = BodyAndOptions<
    "put",
    "/collections/{collectionId}/collecting",
    never
>[0];

export type WaitingThing = ApiAnswer<
    "get",
    "/collections/{collectionId}/waiting-things"
>["things"][number];

const collectingKey = (collectionId: string) => [
    ...COLLECTIONS_KEY,
    "collecting",
    collectionId,
];

const waitingKey = (collectionId: string) => [
    ...COLLECTIONS_KEY,
    "waiting",
    collectionId,
];

export function useCollecting(collectionId: string) {
    return useQuery<Collecting, ApiError>({
        queryKey: collectingKey(collectionId),
        queryFn: ({ signal }) =>
            api.get(
                withIds("/collections/{collectionId}/collecting", {
                    collectionId,
                }),
                { signal },
            ),
    });
}

/** Starts and stops collecting. The link stays the same, so a printed code works again later. */
export function useChangeCollecting(collectionId: string) {
    const queryClient = useQueryClient();
    const path = withIds("/collections/{collectionId}/collecting", {
        collectionId,
    });
    const onSettled = () => {
        void reloadLinks(queryClient, {
            kind: "COLLECTION",
            itemId: collectionId,
        });

        return queryClient.invalidateQueries({
            queryKey: collectingKey(collectionId),
        });
    };

    const start = useMutation<Collecting, ApiError, CollectingRules>({
        mutationFn: (rules) => api.put(path, rules),
        onSettled,
    });

    const stop = useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(path),
        onSettled,
    });

    return { start, stop };
}

export function useWaitingThings(collectionId: string) {
    return useQuery<WaitingThing[], ApiError>({
        queryKey: waitingKey(collectionId),
        queryFn: async ({ signal }) => {
            const { things } = await api.get(
                withIds("/collections/{collectionId}/waiting-things", {
                    collectionId,
                }),
                { signal },
            );

            return things;
        },
    });
}

export function useDecide(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, { ids: string[]; keeps: boolean }>({
        mutationFn: ({ ids, keeps }) =>
            api.post(
                withIds(
                    keeps
                        ? "/collections/{collectionId}/waiting-things/keep"
                        : "/collections/{collectionId}/waiting-things/delete",
                    { collectionId },
                ),
                { ids },
            ),
        // Also the page of the collection, because it has new things now.
        onSettled: () => reloadCollections(queryClient),
    });
}
