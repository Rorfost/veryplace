import {
    type QueryClient,
    useMutation,
    useQueryClient,
} from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { reloadCollections } from "@/features/collections/mutations";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
import { DASHBOARD_KEY } from "@/lib/query-client";
import {
    findTask,
    type Task,
    TASK_LISTS_KEY,
    taskKey,
    TASKS_KEY,
} from "./queries";
import { forgetTask, showTask } from "./task-cache";

type NewReminder = Omit<NonNullable<Task["reminder"]>, "comesAt">;

export type NewTask = Pick<Task, "title" | "due" | "priority" | "tagIds"> & {
    /** Where it goes too. */
    collectionId?: string;
};

export type TaskChange = Partial<
    Pick<Task, "title" | "description" | "tagIds" | "priority" | "due">
> & { reminder?: NewReminder | null; done?: boolean };

/** After these, a task may belong to another place in the list. */
const MOVES = ["tagIds", "priority", "due"] as const;

/** Two changes of the same task never overtake each other. */
const scopeOf = (taskId: string) => ({ id: `task ${taskId}` });

function reloadLists(queryClient: QueryClient) {
    void queryClient.invalidateQueries({ queryKey: DASHBOARD_KEY });

    return queryClient.invalidateQueries({ queryKey: TASK_LISTS_KEY });
}

export function useAddTask() {
    const queryClient = useQueryClient();

    return useMutation<Task, ApiError, NewTask>({
        mutationFn: ({ due, collectionId, ...task }) =>
            api.post(
                "/tasks",
                { ...task, due: due ?? undefined },
                { query: { collectionId } },
            ),
        // Only the backend knows the right place in each list.
        onSuccess: (_task, { collectionId }) => {
            reloadLists(queryClient);

            if (collectionId) {
                void reloadCollections(queryClient);
            }
        },
    });
}

export const changeKey = (taskId: string) => [...taskKey(taskId), "change"];

/** Everything that a task had before a change. */
type Before = Task | undefined;

/** The user sees the change at once. If it cannot be saved, the old values come back. */
export function useChangeTask(taskId: string) {
    const queryClient = useQueryClient();
    const mutationKey = changeKey(taskId);

    return useMutation<Task, ApiError, TaskChange, Before>({
        mutationKey,
        scope: scopeOf(taskId),
        // The same change twice does no harm, so a lost connection gets some more tries.
        retry: (failures, { status }) => status === 0 && failures < 3,
        mutationFn: (change) =>
            api.patch(withIds("/tasks/{taskId}", { taskId }), change, {
                // It still arrives when the user closes the page.
                keepalive: true,
            }),

        onMutate: async (change) => {
            // An answer that is still on its way may have the old values.
            await queryClient.cancelQueries({
                queryKey: TASKS_KEY,
                predicate: ({ state }) => state.data !== undefined,
            });

            const task = findTask(queryClient, taskId);

            if (task) {
                showTask(queryClient, withChange(task, change));
            }

            return task;
        },

        onError: (error, _change, before) => {
            if (before) {
                showTask(queryClient, before);
            }

            showProblem(error);
        },

        onSuccess: (task) => {
            // An older answer must not hide a newer change.
            if (queryClient.isMutating({ mutationKey }) === 1) {
                showTask(queryClient, task);
            }
        },

        onSettled: (_task, _error, change) => {
            const isSameList = MOVES.every((name) => !(name in change));

            // A done task stays in the open list until the user comes back to it.
            void queryClient.invalidateQueries({
                queryKey: TASK_LISTS_KEY,
                refetchType: isSameList ? "none" : "active",
            });
        },
    });
}

function withChange(
    task: Task,
    { done, reminder, ...values }: TaskChange,
): Task {
    const doneAt = done ? new Date().toISOString() : null;

    return {
        ...task,
        ...values,
        ...(done !== undefined && { doneAt }),
        // Only the backend knows when it comes.
        ...(reminder !== undefined && {
            reminder: reminder && { ...reminder, comesAt: null },
        }),
    };
}

/** The task goes to the trash. "useRestoreTask" brings it back. */
export function useDeleteTask(taskId: string) {
    const queryClient = useQueryClient();

    return useMutation<void, ApiError, void>({
        scope: scopeOf(taskId),
        mutationFn: () => api.delete(withIds("/tasks/{taskId}", { taskId })),
        onSuccess: () => {
            forgetTask(queryClient, taskId);
            void reloadLists(queryClient);
        },
    });
}

export function useRestoreTask(taskId: string) {
    const queryClient = useQueryClient();

    return useMutation<Task, ApiError, void>({
        scope: scopeOf(taskId),
        mutationFn: () =>
            api.post(withIds("/tasks/{taskId}/restore", { taskId })),
        onSuccess: () => reloadLists(queryClient),
    });
}
