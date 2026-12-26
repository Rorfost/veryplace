import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useItemCache } from "@/features/sharing/owner/use-item-cache";
import { api, type ApiError } from "@/lib/api-client";
import type { BodyAndOptions } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";
import { FORGET_AT_ONCE } from "@/lib/query-client";
import { fileKey, FILES_KEY, type FileShare, type SavedFile } from "../queries";

type NewShare = BodyAndOptions<"post", "/files/{fileId}/share", never>[0];

type ShareChanges = BodyAndOptions<"patch", "/files/{fileId}/share", never>[0];

const sharePath = (fileId: string) =>
    withIds("/files/{fileId}/share", { fileId });

export function useShareFile(fileId: string) {
    const { showShare, checkAfter } = useShareCache(fileId);

    return useMutation<FileShare, ApiError, NewShare>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (rules) => api.post(sharePath(fileId), rules),
        onSuccess: showShare,
        onError: checkAfter,
    });
}

/** Changes only the fields that it gets. null removes a rule. */
export function useUpdateFileShare(fileId: string) {
    const { showShare, checkAfter } = useShareCache(fileId);

    return useMutation<FileShare, ApiError, ShareChanges>({
        gcTime: FORGET_AT_ONCE,
        mutationFn: (changes) => api.patch(sharePath(fileId), changes),
        onSuccess: showShare,
        onError: checkAfter,
    });
}

/** Deletes the link. The file stays. */
export function useStopSharing(fileId: string) {
    const { showShare, checkAfter } = useShareCache(fileId);

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(sharePath(fileId)),
        onSuccess: () => showShare(null),
        onError: checkAfter,
    });
}

/** The backend answers only with the link, but the page needs the whole file. */
function useShareCache(fileId: string) {
    const queryClient = useQueryClient();
    const cache = useItemCache<SavedFile>(FILES_KEY);

    return {
        showShare(share: FileShare | null) {
            const file = queryClient.getQueryData<SavedFile>(fileKey(fileId));

            if (file) {
                cache.showSaved({ ...file, share });
            }
        },

        checkAfter(error: ApiError) {
            // The user made the link in another tab, so the page must show it.
            if (error.code === "FILE_ALREADY_SHARED") {
                void queryClient.invalidateQueries({
                    queryKey: fileKey(fileId),
                });
            }

            cache.checkAfter(error);
        },
    };
}
