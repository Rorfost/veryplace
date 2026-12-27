import { type InfiniteData, useInfiniteQuery } from "@tanstack/react-query";
import type { ApiError } from "@/lib/api-client";

type Page = { nextCursor: string | null };

type PageOptions = { signal: AbortSignal; cursor?: { cursor: string } };

/** A long list for the admin that comes in pages. */
export function usePages<List extends Page>(
    queryKey: unknown[],
    loadPage: (options: PageOptions) => Promise<List>,
) {
    return useInfiniteQuery<
        List,
        ApiError,
        InfiniteData<List>,
        unknown[],
        string | null
    >({
        queryKey,
        queryFn: ({ pageParam: cursor, signal }) =>
            loadPage({ signal, cursor: cursor ? { cursor } : undefined }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}
