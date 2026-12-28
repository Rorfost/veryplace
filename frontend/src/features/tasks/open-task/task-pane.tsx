import { LoadingIndicator } from "@/components/ui/spinner";
import { ItemProblem } from "@/features/sharing/owner/item-problem";
import { useTask } from "../queries";
import { TaskDetails } from "./task-details";

/** The open task, or why it cannot open. */
export function TaskPane({ taskId }: { taskId: string }) {
    const task = useTask(taskId);

    // Another device may have deleted it.
    const isGone = task.error?.code === "TASK_NOT_FOUND";

    if (task.data && !isGone) {
        return <TaskDetails task={task.data} now={task.dataUpdatedAt} />;
    }

    if (task.isError) {
        return (
            <div className="p-5 md:p-8">
                <ItemProblem
                    kind="task"
                    error={task.error}
                    loading={task.isFetching}
                    onTryAgain={() => task.refetch()}
                    listHref="/tasks"
                />
            </div>
        );
    }

    return (
        <LoadingIndicator className="m-auto animate-appear p-8 [animation-delay:0.3s] motion-reduce:[animation-duration:1ms]">
            Opening the task…
        </LoadingIndicator>
    );
}
