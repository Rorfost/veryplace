import { useMutation } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { leaveTo } from "@/lib/fresh-page";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { startDownload } from "@/lib/start-download";
import type { SharedLink } from "../shared-link";
import { rememberSurprise } from "./collection/surprise-opening";
import { saveVisit } from "./collection/visit";

export type OpenedItem = ApiAnswer<"post", "/shared-items/{code}/opens">;

/**
 * Counts one open and gives the content. For a link, the browser then goes to the website. For a
 * file, it starts the download.
 */
export function useOpenSharedItem(link: SharedLink) {
    return useMutation<OpenedItem, ApiError, { password?: string }>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: ({ password }) => {
            // For the numbers of the owner. It is empty when the browser does not say it.
            const body = { password, referrer: document.referrer || undefined };

            return "code" in link
                ? api.post(withIds("/shared-items/{code}/opens", link), body)
                : api.post(
                      withIds("/shared-items/{username}/{name}/opens", link),
                      body,
                  );
        },
        onSuccess: ({ targetUrl, file, collection }) => {
            if (targetUrl) {
                leaveTo(targetUrl);
            }

            if (file) {
                startDownload(file.downloadUrl);
            }

            if (collection) {
                saveVisit(link, collection.visitKey);

                if (collection.isSurprise) {
                    rememberSurprise(collection.visitKey);
                }
            }
        },
    });
}
