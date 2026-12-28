import { type InfiniteData, useInfiniteQuery } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";

type Secrets = ApiAnswer<"get", "/secrets">;

/** What the owner can see. The secret itself is not a part of it, because nobody but the reader gets it. */
export type Secret = Secrets["items"][number];

export const SECRETS_KEY = ["secrets"];

/** The newest first. They come in pages. */
export function useSecrets() {
    return useInfiniteQuery<
        Secrets,
        ApiError,
        InfiniteData<Secrets>,
        string[],
        string | null
    >({
        queryKey: SECRETS_KEY,
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/secrets", { signal, query: cursor ? { cursor } : {} }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}
