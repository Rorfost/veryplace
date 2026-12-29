import { useQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

/** A collection with everything in it. */
export type Collection = ApiAnswer<"get", "/collections/{collectionId}">;

/** What the list shows of a collection. */
export type CollectionPreview = ApiAnswer<
    "get",
    "/collections"
>["items"][number];

/** Something in a collection, and its place there. */
export type PlacedThing = Collection["things"][number];

/** A heading between the things. */
export type Section = Collection["sections"][number];

export type ThingKind = PlacedThing["kind"];

/** Something that can go into a collection. */
export type ThingReference = Pick<PlacedThing, "kind" | "id">;

/** Every request about the collections of the user starts with it. */
export const COLLECTIONS_KEY = ["collections"];

export const COLLECTION_LIST_KEY = [...COLLECTIONS_KEY, "list"];

export const collectionKey = (collectionId: string) => [
    ...COLLECTIONS_KEY,
    "one",
    collectionId,
];

/** All of them. The one that the user changed last comes first. */
export function useCollections() {
    return useQuery<CollectionPreview[], ApiError>({
        queryKey: COLLECTION_LIST_KEY,
        queryFn: async ({ signal }) =>
            (await api.get("/collections", { signal })).items,
    });
}

export const loadCollection = (collectionId: string, signal?: AbortSignal) =>
    api.get(withIds("/collections/{collectionId}", { collectionId }), {
        signal,
    });

/** @param collectionId without one, nothing loads */
export function useCollection(collectionId: string | undefined) {
    return useQuery<Collection, ApiError>({
        queryKey: collectionKey(collectionId ?? "none"),
        queryFn: ({ signal }) => loadCollection(collectionId!, signal),
        enabled: collectionId !== undefined,
    });
}

/** In which collections something is. */
export function usePlaces({ kind, id }: ThingReference, isNeeded = true) {
    return useQuery({
        queryKey: [...COLLECTIONS_KEY, "places", kind, id],
        queryFn: async ({ signal }) => {
            const { items } = await api.get("/collection-places", {
                signal,
                query: { kind, thingId: id },
            });

            return items;
        },
        enabled: isNeeded,
    });
}
