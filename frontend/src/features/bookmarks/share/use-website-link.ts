import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { NewRules, RuleChanges } from "@/features/sharing/box/share";
import { type Link, LINKS_KEY } from "@/features/sharing/links/queries";
import { useItemCache } from "@/features/sharing/owner/use-item-cache";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";

/** The newest short link of the user to a website, and what the user can do with it. */
export function useWebsiteLink(url: string) {
    const queryClient = useQueryClient();
    const cache = useItemCache<Link>(LINKS_KEY);
    const queryKey = [...LINKS_KEY, "to", url];

    const found = useQuery<Link | null, ApiError>({
        queryKey,
        queryFn: async ({ signal }) => {
            const { items } = await api.get("/links", {
                signal,
                query: { targetUrl: url },
            });

            return items[0] ?? null;
        },
    });

    function show(link: Link) {
        queryClient.setQueryData(queryKey, link);
        cache.showSaved(link);
    }

    // The rules can have a password, so nothing remembers them.
    const create = useMutation<Link, ApiError, NewRules>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (rules) => api.post("/links", { targetUrl: url, ...rules }),
        onSuccess: show,
    });

    const change = useMutation<
        Link,
        ApiError,
        { linkId: string; changes: RuleChanges }
    >({
        gcTime: FORGET_AT_ONCE,
        mutationFn: ({ linkId, changes }) =>
            api.patch(withIds("/links/{linkId}", { linkId }), changes),
        onSuccess: show,
        onError: cache.checkAfter,
    });

    return { found, create, change };
}
