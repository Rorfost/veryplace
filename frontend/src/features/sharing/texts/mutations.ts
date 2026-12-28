import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { useItemCache } from "../owner/use-item-cache";
import { type SharedText, TEXTS_KEY } from "./queries";
import { type TextValues, toNewText } from "./schemas";

type TextChanges = BodyAndOptions<"patch", "/texts/{textId}", never>[0];

export function useCreateText() {
    const cache = useItemCache<SharedText>(TEXTS_KEY);

    return useMutation<SharedText, ApiError, TextValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/texts", toNewText(values)),
        onSuccess: cache.showSaved,
    });
}

/** Changes only the fields that it gets. null removes a rule or the title. */
export function useUpdateText(textId: string) {
    const cache = useItemCache<SharedText>(TEXTS_KEY);

    return useMutation<SharedText, ApiError, TextChanges>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (changes) =>
            api.patch(withIds("/texts/{textId}", { textId }), changes),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}

export function useDeleteText(textId: string) {
    const cache = useItemCache<SharedText>(TEXTS_KEY);

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/texts/{textId}", { textId })),
        onSuccess: () => cache.forget(textId),
    });
}
