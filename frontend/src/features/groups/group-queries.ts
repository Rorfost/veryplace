import {
    type QueryClient,
    useMutation,
    useQuery,
    useQueryClient,
} from "@tanstack/react-query";
import type { ApiError } from "@/lib/api-client";
import { BOOKMARKS_KEY } from "@/features/bookmarks/queries";
import { NOTE_LISTS_KEY, SAVED_NOTES_KEY } from "@/features/notes/queries";
import { TASKS_KEY } from "@/features/tasks/queries";
import {
    type FolderKind,
    type Group,
    type GroupKind,
    groupKinds,
} from "./group-kinds";

const groupsKey = (kind: GroupKind) => ["groups", kind];

/** All folders of one kind or all tags of the user, from A to Z. */
export function useGroups(kind: GroupKind) {
    return useQuery<Group[], ApiError>({
        queryKey: groupsKey(kind),
        queryFn: ({ signal }) => groupKinds[kind].load(signal),
    });
}

/** The numbers of the folders change with every thing that comes, goes or moves. */
export function reloadFolders(queryClient: QueryClient, kind: FolderKind) {
    return queryClient.invalidateQueries({ queryKey: groupsKey(kind) });
}

export function useCreateGroup(kind: GroupKind) {
    const queryClient = useQueryClient();

    return useMutation<Group, ApiError, string>({
        mutationFn: groupKinds[kind].create,
        // So the user can choose it at once.
        onSuccess: (group) =>
            changeGroups(queryClient, kind, (groups) => [...groups, group]),
    });
}

export function useRenameGroup(kind: GroupKind, id: string) {
    const queryClient = useQueryClient();

    return useMutation<Group, ApiError, string>({
        mutationFn: (name) => groupKinds[kind].rename(id, name),
        onSuccess: ({ name }) =>
            changeGroups(queryClient, kind, (groups) =>
                groups.map((group) =>
                    group.id === id ? { ...group, name } : group,
                ),
            ),
    });
}

/** The things in it stay. They only leave the folder, or lose the tag. */
export function useDeleteGroup(kind: GroupKind, id: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        mutationFn: () => groupKinds[kind].remove(id),
        onSuccess: () => {
            changeGroups(queryClient, kind, (groups) =>
                groups.filter((group) => group.id !== id),
            );

            void queryClient.invalidateQueries({ queryKey: NOTE_LISTS_KEY });
            void queryClient.invalidateQueries({ queryKey: SAVED_NOTES_KEY });
            void queryClient.invalidateQueries({ queryKey: TASKS_KEY });
            void queryClient.invalidateQueries({ queryKey: BOOKMARKS_KEY });
        },
    });
}

function changeGroups(
    queryClient: QueryClient,
    kind: GroupKind,
    change: (groups: Group[]) => Group[],
) {
    queryClient.setQueryData<Group[]>(
        groupsKey(kind),
        (groups) => groups && change(groups).sort(byName),
    );
}

const byName = (one: Group, other: Group) => one.name.localeCompare(other.name);
