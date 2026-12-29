import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { NOTE_LISTS_KEY, type NoteListFilter } from "@/features/notes/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import {
    type Collection,
    collectionKey,
    COLLECTIONS_KEY,
    loadCollection,
    type PlacedThing,
    type ThingReference,
} from "./queries";

export type CollectionValues = { name: string; description: string };

/** Also the lists that show only the things of one collection. */
export function reloadCollections(queryClient: QueryClient) {
    void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
    void queryClient.invalidateQueries({
        queryKey: NOTE_LISTS_KEY,
        predicate: ({ queryKey }) =>
            (queryKey.at(-1) as NoteListFilter).collectionId !== undefined,
    });

    return queryClient.invalidateQueries({ queryKey: COLLECTIONS_KEY });
}

export function useCreateCollection() {
    const queryClient = useQueryClient();

    return useMutation<Collection, ApiError, Partial<CollectionValues>>({
        mutationFn: ({ name = "", description }) =>
            api.post("/collections", {
                name,
                description: description || undefined,
            }),
        onSuccess: (collection) => {
            queryClient.setQueryData(collectionKey(collection.id), collection);

            return reloadCollections(queryClient);
        },
    });
}

export function useChangeCollection(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<Collection, ApiError, CollectionValues>({
        mutationFn: ({ name, description }) =>
            api.patch(
                withIds("/collections/{collectionId}", { collectionId }),
                {
                    name,
                    description: description || null,
                },
            ),
        onSuccess: (collection) => {
            queryClient.setQueryData(collectionKey(collectionId), collection);
            void reloadCollections(queryClient);
        },
    });
}

/** The collection goes to the trash, and its things stay. "useRestoreCollection" brings it back. */
export function useDeleteCollection(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () =>
            api.delete(
                withIds("/collections/{collectionId}", { collectionId }),
            ),
        onSuccess: () =>
            void queryClient.invalidateQueries({
                queryKey: COLLECTIONS_KEY,
                // Its page is still open for a moment, and must not ask for something that is gone.
                predicate: ({ queryKey }) => !queryKey.includes(collectionId),
            }),
    });
}

export function useRestoreCollection(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<Collection, ApiError, void>({
        mutationFn: () =>
            api.post(
                withIds("/collections/{collectionId}/restore", {
                    collectionId,
                }),
            ),
        onSuccess: () => void reloadCollections(queryClient),
    });
}

/** Also for a place without a component, such as an upload that ends. */
export const putInto = (collectionId: string, things: ThingReference[]) =>
    api.post(withIds("/collections/{collectionId}/things", { collectionId }), {
        things: things.map(({ kind, id }) => ({ kind, id })),
    });

type Added = { collectionId: string; things: ThingReference[] };

export function useAddThings() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Added>({
        mutationFn: ({ collectionId, things }) => putInto(collectionId, things),
        onSuccess: () => reloadCollections(queryClient),
    });
}

type Removed = { collectionId: string; placeId: string };

/** The thing itself stays. */
export function useRemoveThing() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Removed>({
        mutationFn: (place) =>
            api.delete(
                withIds("/collections/{collectionId}/things/{placeId}", place),
            ),
        onSuccess: (_answer, { collectionId, placeId }) => {
            showThings(queryClient, collectionId, (things) =>
                things.filter((thing) => thing.placeId !== placeId),
            );

            return reloadCollections(queryClient);
        },
    });
}

type PutBack = { thing: ThingReference; after: ThingReference | undefined };

/** After "Take out". The thing comes back to where it was. */
export function usePutBack(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, PutBack>({
        mutationFn: async ({ thing, after }) => {
            await putInto(collectionId, [thing]);

            const { things } = await loadCollection(collectionId);
            const placeOf = (wanted: ThingReference | undefined) =>
                things.find(
                    ({ kind, id }) =>
                        kind === wanted?.kind && id === wanted?.id,
                )?.placeId;

            await sendMove(collectionId, placeOf(thing)!, placeOf(after));
        },
        onSettled: () => reloadCollections(queryClient),
    });
}

/** @param after the place right before the new one. Without it, the thing moves to the start */
const sendMove = (collectionId: string, placeId: string, after?: string) =>
    api.patch(
        withIds("/collections/{collectionId}/things/{placeId}", {
            collectionId,
            placeId,
        }),
        { afterPlaceId: after ?? null },
    );

type Move = {
    placeId: string;
    /** All places in the new order. */
    order: string[];
};

/** The user sees the new order at once. */
export function useMoveThing(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Move>({
        // One after the other, so the last one always wins.
        scope: { id: `collection ${collectionId}` },
        mutationFn: ({ placeId, order }) =>
            sendMove(collectionId, placeId, order[order.indexOf(placeId) - 1]),
        onMutate: async ({ order }) => {
            // An answer that is still on its way may have the old order.
            await queryClient.cancelQueries({
                queryKey: collectionKey(collectionId),
            });
            showThings(queryClient, collectionId, (things) =>
                things.toSorted(
                    (one, other) =>
                        order.indexOf(one.placeId) -
                        order.indexOf(other.placeId),
                ),
            );
        },
        onError: (error) => {
            showProblem(error);
            void reloadCollections(queryClient);
        },
    });
}

function showThings(
    queryClient: QueryClient,
    collectionId: string,
    change: (things: PlacedThing[]) => PlacedThing[],
) {
    queryClient.setQueryData<Collection>(
        collectionKey(collectionId),
        (collection) =>
            collection && { ...collection, things: change(collection.things) },
    );
}
