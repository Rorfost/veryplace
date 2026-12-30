import { type InfiniteData, useInfiniteQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { collectionKey } from "../queries";

type History = ApiAnswer<"get", "/collections/{collectionId}/history">;

export type HistoryEntry = History["items"][number];

/** What people did in a collection of the user. The newest is first, and it comes in pages. */
export function useHistory(collectionId: string) {
    return useInfiniteQuery<
        History,
        ApiError,
        InfiniteData<History>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...collectionKey(collectionId), "history"],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get(
                withIds("/collections/{collectionId}/history", {
                    collectionId,
                }),
                { signal, query: { ...(cursor && { cursor }) } },
            ),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The user comes here to see what is new.
        staleTime: 0,
    });
}
