import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type SearchResults = ApiAnswer<"post", "/search">;

export type FoundItem = SearchResults["items"][number];

/** Which results the user wants. Empty for all of them. */
export type SearchFilter = {
    kind?: FoundItem["kind"];
    period?: "WEEK" | "MONTH" | "YEAR";
};

/**
 * Everything of the user that has these words, the best results first. They come in pages.
 *
 * @param options.showsNewest without words, it finds the newest things
 */
export function useSearch(
    words: string,
    filter: SearchFilter,
    { showsNewest = false } = {},
) {
    return useInfiniteQuery<
        SearchResults,
        ApiError,
        InfiniteData<SearchResults>,
        readonly unknown[],
        string | null
    >({
        queryKey: ["search", words, filter],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.post(
                "/search",
                { words, ...filter, ...(cursor && { cursor }) },
                { signal },
            ),
        enabled: showsNewest || words !== "",
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old results stay for the short time until the new ones arrive.
        placeholderData: keepPreviousData,
    });
}
