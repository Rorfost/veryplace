import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { NOTE_LISTS_KEY, type NoteListFilter } from "@/features/notes/queries";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import {
    type Collection,
    collectionKey,
    COLLECTIONS_KEY,
    loadCollection,
    type Section,
    type ThingReference,
} from "./queries";
import {
    moveBehind,
    type Row,
    toPlaceChange,
    toRows,
} from "./open-collection/rows";
import { withTick } from "./steps/with-tick";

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

type CollectionChanges = BodyAndOptions<
    "patch",
    "/collections/{collectionId}",
    never
>[0];

/** What is not in the changes stays the same. */
export function useChangeCollection(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<Collection, ApiError, CollectionChanges>({
        mutationFn: (changes) =>
            api.patch(
                withIds("/collections/{collectionId}", { collectionId }),
                changes,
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
            showCollection(queryClient, collectionId, ({ things }) => ({
                things: things.filter((thing) => thing.placeId !== placeId),
            }));

            return reloadCollections(queryClient);
        },
    });
}

type PutBack = {
    thing: ThingReference;
    /** The row right above it. */
    after: Row | undefined;
};

/** After "Take out". The thing comes back to where it was. */
export function usePutBack(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, PutBack>({
        mutationFn: async ({ thing, after }) => {
            await putInto(collectionId, [thing]);

            // Something that comes back has a new place, also the one above it.
            const rows = toRows(await loadCollection(collectionId));
            const placeOf = ({ kind, id }: ThingReference) =>
                rows.find(
                    ({ thing }) => thing?.kind === kind && thing.id === id,
                );
            const rowAbove = after?.thing ? placeOf(after.thing) : after;

            await sendMove(collectionId, placeOf(thing)!.id, rowAbove);
        },
        onSettled: () => reloadCollections(queryClient),
    });
}

/** @param after the row right before the new place. Without it, the thing moves to the start */
const sendMove = (
    collectionId: string,
    placeId: string,
    after: Row | undefined,
) =>
    api.patch(
        withIds("/collections/{collectionId}/things/{placeId}", {
            collectionId,
            placeId,
        }),
        toPlaceChange(after),
    );

type Move = { placeId: string; after: Row | undefined };

/** The user sees the new order at once. */
export function useMoveThing(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Move>({
        // One after the other, so the last one always wins.
        scope: { id: `collection ${collectionId}` },
        mutationFn: ({ placeId, after }) =>
            sendMove(collectionId, placeId, after),
        onMutate: async ({ placeId, after }) => {
            // An answer that is still on its way may have the old order.
            await queryClient.cancelQueries({
                queryKey: collectionKey(collectionId),
            });
            showCollection(queryClient, collectionId, (collection) => ({
                things: moveBehind(collection, placeId, after),
            }));
        },
        onError: (error) => {
            showProblem(error);
            void reloadCollections(queryClient);
        },
    });
}

type Privacy = { collectionId: string; placeId: string; isPrivate: boolean };

/** Hides something from the visitors of one collection, or shows it to them again. */
export function useChangePrivacy() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, Privacy>({
        mutationFn: ({ isPrivate, ...place }) =>
            api.patch(
                withIds("/collections/{collectionId}/things/{placeId}", place),
                { isPrivate },
            ),
        onSuccess: () => reloadCollections(queryClient),
    });
}

/** The own progress in a collection with steps. The user sees the click at once. */
export function useTickSteps(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, { placeId: string; isTicked: boolean }>({
        scope: { id: `steps ${collectionId}` },
        mutationFn: ({ placeId, isTicked }) =>
            api.put(
                withIds("/collections/{collectionId}/ticks", { collectionId }),
                { placeIds: [placeId], isTicked },
            ),
        onMutate: ({ placeId, isTicked }) =>
            showCollection(queryClient, collectionId, (collection) => ({
                tickedPlaceIds: withTick(
                    collection.tickedPlaceIds,
                    placeId,
                    isTicked,
                ),
            })),
        onError: (error) => {
            showProblem(error);
            void reloadCollections(queryClient);
        },
    });
}

const sectionPath = (collectionId: string, sectionId: string) =>
    withIds("/collections/{collectionId}/sections/{sectionId}", {
        collectionId,
        sectionId,
    });

/** All changes of the headings in one collection. */
export function useSections(collectionId: string) {
    const queryClient = useQueryClient();
    const onSuccess = () => reloadCollections(queryClient);

    const create = useMutation<Section, ApiError, { title: string }>({
        mutationFn: ({ title }) =>
            api.post(
                withIds("/collections/{collectionId}/sections", {
                    collectionId,
                }),
                { title },
            ),
        onSuccess,
    });

    const change = useMutation<void, ApiError, SectionChange>({
        mutationFn: ({ sectionId, ...changes }) =>
            api.patch(sectionPath(collectionId, sectionId), changes),
        onSuccess,
    });

    const remove = useMutation<void, ApiError, string>({
        mutationFn: (sectionId) =>
            api.delete(sectionPath(collectionId, sectionId)),
        onSuccess,
    });

    return { create, change, remove };
}

type SectionChange = {
    sectionId: string;
    title?: string;
    /** The section right before the new place, or null for the start. */
    afterSectionId?: string | null;
};

function showCollection(
    queryClient: QueryClient,
    collectionId: string,
    change: (collection: Collection) => Partial<Collection>,
) {
    queryClient.setQueryData<Collection>(
        collectionKey(collectionId),
        (collection) => collection && { ...collection, ...change(collection) },
    );
}
