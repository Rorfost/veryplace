import { CalendarIcon } from "lucide-react";
import { cn } from "cn";
import { nameOfMoment } from "@/lib/calendar-day";
import type { Task } from "../queries";

/** The day is over, and the task is still open. */
export const isOverdue = ({ due, doneAt }: Task, today: string) =>
    due !== null && doneAt === null && due.date < today;

type DueTextProps = { task: Task; today: string };

/** When a task in the list is due. In the list, "Today" is already above the task. */
export function DueText({ task, today }: DueTextProps) {
    const { due } = task;

    if (!due) {
        return null;
    }

    const text = due.date === today ? due.time : nameOfMoment(due, today);

    return (
        text && (
            <span
                className={cn(
                    "flex items-center gap-1 tabular-nums",
                    isOverdue(task, today) && "text-error",
                )}
            >
                <CalendarIcon aria-hidden="true" className="size-3.5" />
                <span className="sr-only">Due</span>
                {text}
            </span>
        )
    );
}
