import {
    type InfiniteData,
    type keepPreviousData,
    useInfiniteQuery,
} from "@tanstack/react-query";
import type { ApiError } from "@/lib/api-client";

type Page = { nextCursor: string | null };

type PageOptions = { signal: AbortSignal; cursor?: { cursor: string } };

type ListOptions = {
    /** Shows the old rows until the new ones are here. For a list that changes while the admin types. */
    placeholderData?: typeof keepPreviousData;
};

/** A long list for the admin that comes in pages. */
export function usePages<List extends Page>(
    queryKey: unknown[],
    loadPage: (options: PageOptions) => Promise<List>,
    options?: ListOptions,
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
        ...options,
    });
}
