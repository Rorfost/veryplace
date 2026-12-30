import { useMutation, useQueryClient } from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { shrinkPicture } from "@/lib/picture";
import { reloadCollections } from "../mutations";

/** Sharp on every screen, because the cover is never wider than 64rem. */
const MAX_WIDTH = 1600;
/** Our backend accepts a little more. */
const MAX_PIXELS = 3_800_000;

/** Puts a picture of the user on the collection. The browser makes it smaller first. */
export function useOwnCover(collectionId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, File>({
        mutationFn: async (file) => {
            const smaller = await shrinkPicture(file, ({ width, height }) =>
                Math.min(
                    MAX_WIDTH / width,
                    Math.sqrt(MAX_PIXELS / (width * height)),
                ),
            );

            return api.upload(
                withIds("/collections/{collectionId}/cover", { collectionId }),
                new File([smaller], "cover.jpg", { type: smaller.type }),
            );
        },
        onSuccess: () => reloadCollections(queryClient),
    });
}
