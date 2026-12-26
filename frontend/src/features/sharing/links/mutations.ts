import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { type Link, linkKey, LINKS_KEY } from "./queries";
import { type LinkValues, toNewLink } from "./schemas";

/** TanStack Query keeps what was sent for five minutes. A password must not stay that long. */
const FORGET_AT_ONCE = 0;

export function useCreateLink() {
    const queryClient = useQueryClient();

    return useMutation<Link, ApiError, LinkValues>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (values) => api.post("/links", toNewLink(values)),
        onSuccess: (link) => {
            void queryClient.invalidateQueries({ queryKey: LINKS_KEY });
            queryClient.setQueryData(linkKey(link.id), link);
        },
    });
}
