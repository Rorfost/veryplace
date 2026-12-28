import { type InfiniteData, useInfiniteQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type Trash = ApiAnswer<"get", "/trash">;

export type TrashedItem = Trash["items"][number];

export const TRASH_KEY = ["trash"];

/** Everything that the user deleted, the last deleted first. It comes in pages. */
export function useTrash() {
    return useInfiniteQuery<
        Trash,
        ApiError,
        InfiniteData<Trash>,
        string[],
        string | null
    >({
        queryKey: TRASH_KEY,
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/trash", { signal, query: cursor ? { cursor } : {} }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}
