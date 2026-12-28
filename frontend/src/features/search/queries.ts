import {
    type InfiniteData,
    keepPreviousData,
    useInfiniteQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

export type SearchResults = ApiAnswer<"post", "/search">;

export type FoundItem = SearchResults["items"][number];

/** Everything of the user that has these words, the best results first. They come in pages. */
export function useSearch(words: string) {
    return useInfiniteQuery<
        SearchResults,
        ApiError,
        InfiniteData<SearchResults>,
        readonly unknown[],
        string | null
    >({
        queryKey: ["search", words],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.post(
                "/search",
                { words, ...(cursor && { cursor }) },
                { signal },
            ),
        enabled: words !== "",
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old results stay for the short time until the new ones arrive.
        placeholderData: keepPreviousData,
    });
}
