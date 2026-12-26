import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { type Link, linkKey, LINKS_KEY } from "./queries";
import { type LinkValues, toNewLink } from "./schemas";

/** TanStack Query keeps what was sent for five minutes. A password must not stay that long. */
const FORGET_AT_ONCE = 0;

type LinkChanges = BodyAndOptions<"patch", "/links/{linkId}", never>[0];

export function useCreateLink() {
    const queryClient = useQueryClient();

    return useMutation<Link, ApiError, LinkValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/links", toNewLink(values)),
        onSuccess: (link) => showEverywhere(queryClient, link),
    });
}

/** Changes only the fields that it gets. null removes a rule. */
export function useUpdateLink(linkId: string) {
    const queryClient = useQueryClient();

    return useMutation<Link, ApiError, LinkChanges>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (changes) =>
            api.patch(withIds("/links/{linkId}", { linkId }), changes),
        onSuccess: (link) => showEverywhere(queryClient, link),
        onError: ({ status }) => {
            // VeryPlace blocked it, or the user deleted it in another tab.
            if (status === 403 || status === 404) {
                void queryClient.invalidateQueries({ queryKey: LINKS_KEY });
            }
        },
    });
}

export function useDeleteLink(linkId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/links/{linkId}", { linkId })),
        onSuccess: () =>
            queryClient.invalidateQueries({
                queryKey: LINKS_KEY,
                // Its page is still open for a moment, and must not ask for a link that is gone.
                predicate: ({ queryKey }) => !queryKey.includes(linkId),
            }),
    });
}

function showEverywhere(queryClient: QueryClient, link: Link) {
    queryClient.setQueryData(linkKey(link.id), link);

    void queryClient.invalidateQueries({ queryKey: [...LINKS_KEY, "list"] });
}
