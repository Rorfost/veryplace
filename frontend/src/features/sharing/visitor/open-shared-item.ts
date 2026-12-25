import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { leaveTo } from "@/lib/fresh-page";
import type { SharedLink } from "../shared-link";

type OpenedItem = ApiAnswer<"post", "/shared-items/{code}/opens">;

/** Counts one open and goes to the website. */
export function useOpenSharedItem(link: SharedLink) {
    return useMutation<OpenedItem, ApiError, { password?: string }>({
        // Otherwise the password would stay in memory for five minutes.
        gcTime: 0,
        mutationFn: (values) =>
            "code" in link
                ? api.post(withIds("/shared-items/{code}/opens", link), values)
                : api.post(
                      withIds("/shared-items/{username}/{name}/opens", link),
                      values,
                  ),
        onSuccess: ({ targetUrl }) => leaveTo(targetUrl),
    });
}
