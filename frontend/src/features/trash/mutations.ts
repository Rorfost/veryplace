import {
    type InfiniteData,
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { FILES_KEY } from "@/features/files/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { type Trash, TRASH_KEY, type TrashedItem } from "./queries";
import { trashKinds } from "./trash-kinds";

export function useRestoreItem({ id, kind }: TrashedItem) {
    const queryClient = useQueryClient();

    return useMutation<unknown, ApiError, void>({
        mutationFn: () => trashKinds[kind].restore(id),
        onSuccess: () => {
            takeOut(queryClient, id);
            trashKinds[kind].reload(queryClient);
        },
        onError: (error) => checkAfter(queryClient, error),
    });
}

export function useDeleteForever({ id, kind }: TrashedItem) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () =>
            api.delete(withIds("/trash/{kind}/{itemId}", { kind, itemId: id })),
        onSuccess: () => {
            takeOut(queryClient, id);
            reloadSpace(queryClient);
        },
        onError: (error) => checkAfter(queryClient, error),
    });
}

export function useEmptyTrash() {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete("/trash"),
        onSuccess: () => {
            queryClient.setQueryData<InfiniteData<Trash, string | null>>(
                TRASH_KEY,
                {
                    pages: [{ items: [], nextCursor: null }],
                    pageParams: [null],
                },
            );
            reloadSpace(queryClient);
        },
    });
}

/** Shows it at once, before the list loads again. */
function takeOut(queryClient: QueryClient, itemId: string) {
    queryClient.setQueryData<InfiniteData<Trash>>(
        TRASH_KEY,
        (list) =>
            list && {
                ...list,
                pages: list.pages.map((page) => ({
                    ...page,
                    items: page.items.filter(({ id }) => id !== itemId),
                })),
            },
    );

    // The next page moves up by one item.
    void queryClient.invalidateQueries({ queryKey: TRASH_KEY });
}

/** The user restored or deleted it in another tab, or its 30 days are over. */
function checkAfter(queryClient: QueryClient, { status }: ApiError) {
    if (status === 404) {
        void queryClient.invalidateQueries({ queryKey: TRASH_KEY });
    }
}

/** Files that are gone do not use space anymore. */
const reloadSpace = (queryClient: QueryClient) =>
    void queryClient.invalidateQueries({ queryKey: FILES_KEY });
