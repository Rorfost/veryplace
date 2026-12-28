import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { useItemCache } from "../owner/use-item-cache";
import { type Link, LINKS_KEY } from "./queries";
import { type LinkValues, toNewLink } from "./schemas";

type LinkChanges = BodyAndOptions<"patch", "/links/{linkId}", never>[0];

export function useCreateLink() {
    const cache = useItemCache<Link>(LINKS_KEY);

    return useMutation<Link, ApiError, LinkValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/links", toNewLink(values)),
        onSuccess: cache.showSaved,
    });
}

/** Changes only the fields that it gets. null removes a rule. */
export function useUpdateLink(linkId: string) {
    const cache = useItemCache<Link>(LINKS_KEY);

    return useMutation<Link, ApiError, LinkChanges>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (changes) =>
            api.patch(withIds("/links/{linkId}", { linkId }), changes),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}

export function useDeleteLink(linkId: string) {
    const cache = useItemCache<Link>(LINKS_KEY);

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/links/{linkId}", { linkId })),
        onSuccess: () => cache.forget(linkId),
    });
}
