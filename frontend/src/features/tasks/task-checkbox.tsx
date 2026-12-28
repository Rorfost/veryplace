import { cn } from "cn";
import { Checkbox } from "@/components/ui/checkbox";
import { useChangeTask } from "./mutations";
import type { Task } from "./queries";

type TaskCheckboxProps = { task: Task; className?: string };

type DoneBoxProps = {
    title: string;
    isDone: boolean;
    onChange: (isDone: boolean) => void;
    className?: string;
};

/** Marks a task as done, or opens it again. */
export function TaskCheckbox({ task, className }: TaskCheckboxProps) {
    const change = useChangeTask(task.id);

    return (
        <DoneBox
            title={task.title}
            isDone={task.doneAt !== null}
            onChange={(done) => change.mutate({ done })}
            className={className}
        />
    );
}

/** Only the look, for a place that knows by itself if the task is done. */
export function DoneBox({ title, isDone, onChange, className }: DoneBoxProps) {
    return (
        <Checkbox
            aria-label={`Done: ${title}`}
            checked={isDone}
            onCheckedChange={(checked) => onChange(checked)}
            className={cn(
                // Looks smaller, but the area that reacts to a finger is still 44 px.
                "relative size-6 rounded-full after:absolute after:-inset-2.5",
                className,
            )}
        />
    );
}
