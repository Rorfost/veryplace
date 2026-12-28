import type { InfiniteData, QueryClient } from "@tanstack/react-query";
import { type Task, TASK_LISTS_KEY, taskKey, type Tasks } from "./queries";

/**
 * Shows a changed task at once, without asking the backend. It keeps its place in the lists, also
 * when it is done, so nothing moves while the user clicks. The next load tidies up.
 */
export function showTask(queryClient: QueryClient, task: Task) {
    queryClient.setQueryData<Task>(taskKey(task.id), (old) => old && task);

    changeLists(queryClient, (items) =>
        items.map((item) => (item.id === task.id ? task : item)),
    );
}

/** After the user deleted a task. */
export function forgetTask(queryClient: QueryClient, taskId: string) {
    // Its page is still open for a moment, and must not ask for a task that is gone.
    queryClient.removeQueries({ queryKey: taskKey(taskId), type: "inactive" });

    changeLists(queryClient, (items) =>
        items.filter(({ id }) => id !== taskId),
    );
}

function changeLists(
    queryClient: QueryClient,
    change: (items: Task[]) => Task[],
) {
    queryClient.setQueriesData<InfiniteData<Tasks>>(
        { queryKey: TASK_LISTS_KEY },
        (list) =>
            list && {
                ...list,
                pages: list.pages.map((page) => ({
                    ...page,
                    items: change(page.items),
                })),
            },
    );
}
