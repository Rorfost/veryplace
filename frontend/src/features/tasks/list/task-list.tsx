import { cn } from "cn";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { LoadingIndicator } from "@/components/ui/spinner";
import { useGroups } from "@/features/groups/group-queries";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { SeveralToCollection } from "@/features/collections/existing-things-dialog";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { momentIn } from "@/lib/calendar-day";
import { countOf } from "@/lib/count-of";
import { type Task, type TaskFilter, useTasks } from "../queries";
import { openFilter } from "../tasks-address";
import { groupByDay } from "./task-groups";
import { TaskRow } from "./task-row";

type TaskListProps = { filter: TaskFilter; openId?: string };

/** The tasks of one view. */
export function TaskList({ filter, openId }: TaskListProps) {
    const tasks = useTasks(filter);
    const tags = useGroups("tag");
    const timeZone = useTimeZone();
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

    const now = tasks.dataUpdatedAt;
    const today = momentIn(timeZone, now).date;
    const count = countOf(items.length, "task");

    const groups = filter.view === "OPEN" ? groupByDay(items, today) : [];
    const hasDates = groups.some(({ name }) => name !== "No date");

    const showRows = (tasks: Task[]) => (
        <ul className="-mx-3 flex flex-col gap-0.5">
            {tasks.map((task) => (
                <TaskRow
                    key={task.id}
                    task={task}
                    tags={tags.data?.filter(({ id }) =>
                        task.tagIds.includes(id),
                    )}
                    isOpen={task.id === openId}
                    now={now}
                    today={today}
                />
            ))}
        </ul>
    );

    return (
        <div
            aria-busy={tasks.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                tasks.isPlaceholderData && "opacity-60",
            )}
        >
            <SeveralToCollection kind="TASK" />
            {hasDates
                ? groups.map(({ name, isLate, tasks }) => (
                      <section key={name} className="not-first:mt-7">
                          <h2
                              className={cn(
                                  "mb-1.5 font-display text-lg font-bold tracking-tight",
                                  isLate && "text-error",
                              )}
                          >
                              {name}
                          </h2>
                          {showRows(tasks)}
                      </section>
                  ))
                : showRows(items)}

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

/** What an empty list says in each view. */
const nothingIn: Record<TaskFilter["view"], string> = {
    OPEN: "Your tasks will be here. Write down the first thing that you want to get done.",
    TODAY: "Nothing is due today.",
    UPCOMING: "Nothing is due after today.",
    OVERDUE: "Nothing is late. Well done!",
    DONE: "Tasks that you finish will be here.",
};

function EmptyList({ filter }: { filter: TaskFilter }) {
    const { view, tagId, priority } = filter;

    if (tagId || priority) {
        return (
            <NothingHere
                text="No tasks here with this filter."
                action="Remove the filter"
                onAction={() => openFilter({ view })}
            />
        );
    }

    return <NoItemsYet text={nothingIn[view]} />;
}
