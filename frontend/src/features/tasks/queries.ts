import {
    type InfiniteData,
    keepPreviousData,
    type QueryClient,
    useInfiniteQuery,
    useQuery,
    useQueryClient,
} from "@tanstack/react-query";
import { api, type ApiError } from "@/lib/api-client";
import type { ApiAnswer } from "@/lib/api-contract";
import { withIds } from "@/lib/api-path";

export type Task = ApiAnswer<"get", "/tasks/{taskId}">;

export type Tasks = ApiAnswer<"get", "/tasks">;

export type Due = NonNullable<Task["due"]>;

export type Priority = Task["priority"];

/** All views except DONE have only open tasks. */
export type View = "OPEN" | "TODAY" | "UPCOMING" | "OVERDUE" | "DONE";

/** Which tasks a list shows. An empty tag or priority does not matter. */
export type TaskFilter = { view: View; priority?: Priority; tagId?: string };

/** Every request about the tasks of the user starts with it. */
export const TASKS_KEY = ["tasks"];

export const TASK_LISTS_KEY = [...TASKS_KEY, "list"];

export const taskKey = (taskId: string) => [...TASKS_KEY, "one", taskId];

/** The task that is due first comes first. They come in pages. */
export function useTasks(filter: TaskFilter) {
    return useInfiniteQuery<
        Tasks,
        ApiError,
        InfiniteData<Tasks>,
        readonly unknown[],
        string | null
    >({
        queryKey: [...TASK_LISTS_KEY, filter],
        queryFn: ({ pageParam: cursor, signal }) =>
            api.get("/tasks", {
                signal,
                query: { ...filter, ...(cursor && { cursor }) },
            }),
        initialPageParam: null,
        getNextPageParam: (page) => page.nextCursor,
        // The old list stays for the short time until the new one arrives.
        placeholderData: keepPreviousData,
    });
}

/** The task that the browser already knows, from its page or from a list. */
export function findTask(queryClient: QueryClient, taskId: string) {
    const lists = queryClient.getQueriesData<InfiniteData<Tasks>>({
        queryKey: TASK_LISTS_KEY,
    });

    return (
        queryClient.getQueryData<Task>(taskKey(taskId)) ??
        lists
            .flatMap(([, list]) => list?.pages ?? [])
            .flatMap(({ items }) => items)
            .find(({ id }) => id === taskId)
    );
}

/** Asks again when the user comes back to the window, because another device may have changed it. */
export function useTask(taskId: string) {
    const queryClient = useQueryClient();

    return useQuery<Task, ApiError>({
        queryKey: taskKey(taskId),
        queryFn: ({ signal }) =>
            api.get(withIds("/tasks/{taskId}", { taskId }), { signal }),
        // The list already has the whole task, so it opens at once.
        initialData: () => findTask(queryClient, taskId),
        initialDataUpdatedAt: 0,
    });
}
