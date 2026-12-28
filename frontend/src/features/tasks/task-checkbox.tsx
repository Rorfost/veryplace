import { cn } from "cn";
import { Checkbox } from "@/components/ui/checkbox";
import { useChangeTask } from "./mutations";
import type { Task } from "./queries";

type TaskCheckboxProps = { task: Task; className?: string };

/** Marks a task as done, or opens it again. */
export function TaskCheckbox({ task, className }: TaskCheckboxProps) {
    const change = useChangeTask(task.id);

    return (
        <Checkbox
            aria-label={`Done: ${task.title}`}
            checked={task.doneAt !== null}
            onCheckedChange={(done) => change.mutate({ done })}
            className={cn(
                // Looks smaller, but the area that reacts to a finger is still 44 px.
                "relative size-5.5 rounded-full after:absolute after:-inset-3",
                className,
            )}
        />
    );
}
