import {
    type InfiniteData,
    useInfiniteQuery,
    useQuery,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { toItemKey } from "../owner/use-item-cache";

export type SharedText = ApiAnswer<"get", "/texts/{textId}">;

type Texts = ApiAnswer<"get", "/texts">;

/** Only the start of the text, because a text can be long. */
export type TextPreview = Texts["items"][number];

/** Every request about the texts of the user starts with it. */
export const TEXTS_KEY = ["texts"];

export const textKey = (textId: string) => toItemKey(TEXTS_KEY, textId);

/** The newest first. They come in pages. */
export function useTexts() {
    return useInfiniteQuery<
        Texts,
        ApiError,
        InfiniteData<Texts>,
        string[],
        string | null
    >({
        queryKey: [...TEXTS_KEY, "list"],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/texts", { signal, query: cursor ? { cursor } : {} }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });
}

export function useText(textId: string) {
    return useQuery<SharedText, ApiError>({
        queryKey: textKey(textId),
        queryFn: ({ signal }) =>
            api.get(withIds("/texts/{textId}", { textId }), { signal }),
    });
}
