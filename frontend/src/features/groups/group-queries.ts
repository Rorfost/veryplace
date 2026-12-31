import {
    type QueryClient,
    useMutation,
    useQuery,
    useQueryClient,
} from "@tanstack/react-query";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { reloadCollections } from "@/features/collections/mutations";
import { NOTE_LISTS_KEY, SAVED_NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { type Group, type GroupKind, groupKinds } from "./group-kinds";

/** All tags of the user, from A to Z. Or all collections, and the last used one comes first. */
export function useGroups(kind: GroupKind) {
    return useQuery<Group[], ApiError>({
        queryKey: groupKinds[kind].queryKey,
        queryFn: ({ signal }) => groupKinds[kind].load(signal),
    });
}

export function useCreateGroup(kind: GroupKind) {
    const queryClient = useQueryClient();

    return useMutation<Group, ApiError, string>({
        mutationFn: groupKinds[kind].create,
        // So the user can choose it at once.
        onSuccess: (group) =>
            kind === "tag"
                ? changeTags(queryClient, (tags) => [...tags, group])
                : reloadCollections(queryClient),
    });
}

export function useRenameTag(tagId: string) {
    const queryClient = useQueryClient();

    return useMutation<Group, ApiError, string>({
        mutationFn: (name) =>
            api.patch(withIds("/tags/{tagId}", { tagId }), { name }),
        onSuccess: ({ name }) =>
            changeTags(queryClient, (tags) =>
                tags.map((tag) => (tag.id === tagId ? { ...tag, name } : tag)),
            ),
    });
}

/** The things with it stay. They only lose the tag. */
export function useDeleteTag(tagId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => api.delete(withIds("/tags/{tagId}", { tagId })),
        onSuccess: () => {
            changeTags(queryClient, (tags) =>
                tags.filter((tag) => tag.id !== tagId),
            );

            void queryClient.invalidateQueries({ queryKey: NOTE_LISTS_KEY });
            void queryClient.invalidateQueries({ queryKey: SAVED_NOTES_KEY });
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY });
            void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
        },
    });
}

function changeTags(
    queryClient: QueryClient,
    change: (tags: Group[]) => Group[],
) {
    queryClient.setQueryData<Group[]>(
        groupKinds.tag.queryKey,
        (tags) => tags && change(tags).sort(byName),
    );
}

const byName = (one: Group, other: Group) => one.name.localeCompare(other.name);
