import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
} from "@tanstack/react-query";
import type { GroupFilter } from "@/features/groups/group-filter";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type Bookmark = ApiAnswer<"get", "/bookmarks/{bookmarkId}">;

export type Bookmarks = ApiAnswer<"get", "/bookmarks">;

/** Every request about the bookmarks of the user starts with it. */
export const BOOKMARKS_KEY = ["bookmarks"];

/** Most websites answer in this time. */
export const ASK_AGAIN_AFTER = 1500;

/** The newest ones first. They come in pages. */
export function useBookmarks(filter: GroupFilter) {
    return useInfiniteQuery<
        Bookmarks,
        ApiError,
        InfiniteData<Bookmarks>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...BOOKMARKS_KEY, filter],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/bookmarks", {
                signal,
                query: { ...filter, ...(cursor && { cursor }) },
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old list stays for the short time until the new one arrives.
        placeholderData: keepPreviousData,
        // Until the website of a new bookmark has told us its title. The backend stops waiting after a while.
        refetchInterval: ({ state }) =>
            state.data?.pages.some(({ items }) =>
                items.some(({ lookingUp }) => lookingUp),
            )
                ? ASK_AGAIN_AFTER
                : false,
    });
}
