import { useMutation } from "@tanstack/react-query";
import { useItemCache } from "@/features/sharing/owner/use-item-cache";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { FILES_KEY, type SavedFile } from "./queries";

export function useRenameFile(fileId: string) {
    const cache = useItemCache<SavedFile>(FILES_KEY);

    return useMutation<SavedFile, ApiError, string>({
        mutationFn: (name) =>
            api.patch(withIds("/files/{fileId}", { fileId }), { name }),
        onSuccess: cache.showSaved,
        onError: cache.checkAfter,
    });
}

export function useDeleteFile(fileId: string) {
    const cache = useItemCache<SavedFile>(FILES_KEY);

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/files/{fileId}", { fileId })),
        onSuccess: () => cache.forget(fileId),
    });
}
