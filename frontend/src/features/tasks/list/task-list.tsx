import { cn } from "cn";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useGroups } from "@/features/notes/groups/group-queries";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { type TaskFilter, useTasks } from "../queries";
import { openFilter } from "../tasks-address";
import { TaskRow } from "./task-row";

type TaskListProps = { filter: TaskFilter; openId?: string };

/** The tasks of one view. */
export function TaskList({ filter, openId }: TaskListProps) {
    const tasks = useTasks(filter);
    const tags = useGroups("tag");
    const items = tasks.data?.pages.flatMap((page) => page.items) ?? [];

    if (tasks.isPending) {
        return <LoadingIndicator>Loading your tasks…</LoadingIndicator>;
    }

    if (tasks.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your tasks"
                message={tasks.error.message}
                loading={tasks.isFetching}
                onTryAgain={() => tasks.refetch()}
            />
        );
    }

    if (items.length === 0) {
        return <EmptyList filter={filter} />;
    }

    const count = countOf(items.length, "task");

    return (
        <div
            aria-busy={tasks.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                tasks.isPlaceholderData && "opacity-60",
            )}
        >
            <ul className="-mx-3 flex flex-col gap-0.5">
                {items.map((task) => (
                    <TaskRow
                        key={task.id}
                        task={task}
                        tags={tags.data?.filter(({ id }) =>
                            task.tagIds.includes(id),
                        )}
                        isOpen={task.id === openId}
                        now={tasks.dataUpdatedAt}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-5"
                query={tasks}
                shown={`${count} shown`}
                problem="We could not load more tasks"
                more="Show more"
            >
                {tasks.hasNextPage ? `${count} shown` : count}
            </ListEnd>
        </div>
    );
}

function EmptyList({ filter }: { filter: TaskFilter }) {
    if (filter.tagId) {
        return (
            <NothingHere
                text={
                    filter.view === "DONE"
                        ? "No done tasks with this tag."
                        : "No open tasks with this tag."
                }
                action="Show all tags"
                onAction={() => openFilter({ ...filter, tagId: undefined })}
            />
        );
    }

    return (
        <NoItemsYet
            text={
                filter.view === "DONE"
                    ? "Tasks that you finish will be here."
                    : "Your tasks will be here. Write down the first thing that you want to get done."
            }
        />
    );
}
