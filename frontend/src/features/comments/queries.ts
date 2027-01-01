import {
    type InfiniteData,
    useInfiniteQuery,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

type CommentPage = ApiAnswer<"get", "/collections/{collectionId}/comments">;

export type Comment = CommentPage["comments"][number];

const commentsKey = (collectionId: string) => ["comments", collectionId];

/** The newest first. They come in pages. */
export const useComments = (collectionId: string) =>
    useInfiniteQuery<
        CommentPage,
        ApiError,
        InfiniteData<CommentPage>,
        readonly unknown[],
        string | null
    >({
        queryKey: commentsKey(collectionId),
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get(
                withIds("/collections/{collectionId}/comments", {
                    collectionId,
                }),
                { signal, query: { ...(cursor && { cursor }) } },
            ),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
    });

export function useChangeComments(collectionId: string) {
    const queryClient = useQueryClient();
    const reload = () =>
        queryClient.invalidateQueries({ queryKey: commentsKey(collectionId) });

    const write = useMutation<Comment, ApiError, string>({
        mutationFn: (text) =>
            api.post(
                withIds("/collections/{collectionId}/comments", {
                    collectionId,
                }),
                { text },
            ),
        onSuccess: reload,
    });

    const remove = useMutation<void, ApiError, string>({
        mutationFn: (commentId) =>
            api.delete(
                withIds("/collection-comments/{commentId}", { commentId }),
            ),
        onSettled: reload,
    });

    return { write, remove };
}
