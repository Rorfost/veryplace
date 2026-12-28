import Link from "next/link";
import { useQueryClient } from "@tanstack/react-query";
import { cn } from "cn";
import { useChangeTask } from "@/features/tasks/mutations";
import { DoneBox } from "@/features/tasks/task-checkbox";
import { nameOfMoment } from "@/lib/calendar-day";
import { DASHBOARD_KEY } from "@/lib/query-client";
import type { Dashboard } from "./queries";

type DueTaskRowProps = {
    task: Dashboard["tasks"][number];
    /** The day where the user is. */
    today: string;
    /** When the dashboard arrived, in milliseconds. */
    now: number;
};

/** One open task. After a click on the box it stays until the next load, so a wrong click does no harm. */
export function DueTaskRow({ task, today, now }: DueTaskRowProps) {
    const { id, title, due } = task;
    const queryClient = useQueryClient();
    const change = useChangeTask(id);

    // A dashboard that arrived after the click knows it better.
    const isNewer =
        change.isPending || (change.isSuccess && change.submittedAt >= now);
    const isDone = isNewer && change.variables.done === true;
    const isLate = due.date < today && !isDone;

    function changeDone(done: boolean) {
        // An answer that is still on its way may have the old state.
        void queryClient.cancelQueries({ queryKey: DASHBOARD_KEY });
        change.mutate({ done });
    }

    return (
        <li className="-mx-3 flex items-start rounded-lg transition-colors duration-150 hover:bg-muted/60 motion-reduce:transition-none">
            <DoneBox
                title={title}
                isDone={isDone}
                onChange={changeDone}
                className="mt-3 ml-3"
            />

            <Link
                href={`/tasks/${id}`}
                className="min-w-0 flex-1 rounded-lg py-2.5 pr-3 pl-3 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring"
            >
                <span
                    dir="auto"
                    className={cn(
                        "line-clamp-2 font-semibold wrap-anywhere decoration-1 transition-colors duration-200 motion-reduce:transition-none",
                        isDone && "text-muted-foreground line-through",
                    )}
                >
                    {title}
                </span>
                <span
                    className={cn(
                        "block text-sm text-muted-foreground tabular-nums",
                        isLate && "text-error",
                    )}
                >
                    {isDone ? (
                        "Done"
                    ) : (
                        <>
                            <span className="sr-only">Due </span>
                            {nameOfMoment(due, today)}
                        </>
                    )}
                </span>
            </Link>
        </li>
    );
}
