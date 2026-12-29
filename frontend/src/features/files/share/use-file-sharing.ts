import { useQueryClient } from "@tanstack/react-query";
import { useShareActions } from "@/features/sharing/box/use-share-actions";
import { useItemCache } from "@/features/sharing/owner/use-item-cache";
import { withIds } from "@/lib/api-path";
import { fileKey, FILES_KEY, type SavedFile } from "../queries";

/** What the user can do with the link to a file. */
export function useFileSharing(fileId: string) {
    const queryClient = useQueryClient();
    const cache = useItemCache<SavedFile>(FILES_KEY);

    return useShareActions(withIds("/files/{fileId}/share", { fileId }), {
        // The backend answers only with the link, but the page needs the whole file.
        onShare: (share) => {
            const file = queryClient.getQueryData<SavedFile>(fileKey(fileId));

            if (file) {
                cache.showSaved({ ...file, share });
            }
        },

        onError: (error) => {
            // The user made the link in another tab, so the page must show it.
            if (error.code === "FILE_ALREADY_SHARED") {
                void queryClient.invalidateQueries({
                    queryKey: fileKey(fileId),
                });
            }

            cache.checkAfter(error);
        },
    });
}
