import { useState } from "react";
import { CalendarIcon, FlagIcon, PlusIcon } from "lucide-react";
import { cn } from "cn";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Spinner } from "@/components/ui/spinner";
import { toast } from "@/components/ui/toast";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { quietButton } from "@/features/groups/tag-picker";
import {
    addDays,
    inSentence,
    momentIn,
    nameOfMoment,
} from "@/lib/calendar-day";
import { DuePicker } from "../fields/due-picker";
import { PriorityMenu } from "../fields/priority-menu";
import { useAddTask } from "../mutations";
import { findPriority } from "../priorities";
import type { Due, Priority, Task, TaskFilter, View } from "../queries";

/** The same limit as in the backend. */
const MAX_LENGTH = 200;

/** Nobody plans a task that is already done or late. */
export const canAddTo = (view: View) => view !== "DONE" && view !== "OVERDUE";

/** The list below the form. SOON is the one on the dashboard. */
type ListView = View | "SOON";

type NewTaskProps = {
    filter: Omit<TaskFilter, "view"> & { view: ListView };
    /** The task goes there too. */
    collectionId?: string;
    /** For a place that is not a list of tasks. */
    onAdded?: (task: Task) => void;
};

/** Adds one task after the other. A new task fits to the list, so it does not disappear. */
export function NewTask({ filter, collectionId, onAdded }: NewTaskProps) {
    const add = useAddTask();
    const timeZone = useTimeZone();

    const [typed, setTyped] = useState("");
    // Empty until the user starts. From then on the choices stay, so the list below does not jump.
    const [startedAt, setStartedAt] = useState<number>();
    // Empty until the user chooses something else than the list suggests.
    const [chosenDue, setChosenDue] = useState<Due | null>();
    const [chosenPriority, setChosenPriority] = useState<Priority>();

    const today = momentIn(timeZone, startedAt ?? 0).date;
    const due = chosenDue === undefined ? dueIn(filter.view, today) : chosenDue;
    const priority = chosenPriority ?? filter.priority ?? "NONE";
    const { name: priorityName, look } = findPriority(priority);

    async function save(event: React.FormEvent) {
        event.preventDefault();
        const title = typed.trim();

        if (!title) {
            return;
        }

        // The user can already write the next one.
        setTyped("");
        setChosenDue(undefined);
        setChosenPriority(undefined);

        try {
            const task = await add.mutateAsync({
                title,
                due,
                priority,
                tagIds: filter.tagId ? [filter.tagId] : [],
                collectionId,
            });
            onAdded?.(task);
        } catch (error) {
            setTyped((next) => next || title);
            setChosenDue(due);
            setChosenPriority(priority);
            showProblem(error as Error);
            return;
        }

        if (!isInView(filter.view, due, today)) {
            toast.add({
                type: "success",
                title: "Task added",
                description: due
                    ? `It is due ${inSentence(nameOfMoment(due, today))}.`
                    : "It has no due date.",
            });
        }
    }

    const Icon = add.isPending ? Spinner : PlusIcon;

    return (
        <form
            onSubmit={save}
            onFocus={() => setStartedAt(Date.now())}
            className="mt-6 rounded-lg border border-input bg-card transition-[border-color,box-shadow] duration-150 hover:border-input-hover has-[input:focus-visible]:border-ring has-[input:focus-visible]:ring-1 has-[input:focus-visible]:ring-ring motion-reduce:transition-none"
        >
            <label className="flex items-center gap-2.5 pl-3">
                <Icon
                    aria-hidden="true"
                    className="size-4.5 shrink-0 text-muted-foreground"
                />
                <input
                    dir="auto"
                    aria-label="Add a task"
                    placeholder="Add a task"
                    autoComplete="off"
                    enterKeyHint="done"
                    maxLength={MAX_LENGTH}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                    className="h-field min-w-0 flex-1 rounded-r-lg bg-transparent pr-3 text-base outline-none placeholder:text-muted-foreground"
                />
            </label>

            {startedAt && (
                <div className="flex flex-wrap items-center gap-x-1 border-t px-1.5 py-1 motion-safe:animate-appear">
                    <DuePicker
                        due={due}
                        today={today}
                        onChoose={setChosenDue}
                        trigger={
                            <Button
                                type="button"
                                variant="ghost"
                                aria-label={
                                    due
                                        ? `Due: ${nameOfMoment(due, today)}`
                                        : "Add a due date"
                                }
                                className={cn(
                                    quietButton,
                                    due && "text-foreground",
                                )}
                            >
                                <CalendarIcon
                                    aria-hidden="true"
                                    className="size-4"
                                />
                                {due ? nameOfMoment(due, today) : "Due date"}
                            </Button>
                        }
                    />

                    <PriorityMenu
                        chosen={priority}
                        onChoose={setChosenPriority}
                        trigger={
                            <Button
                                type="button"
                                variant="ghost"
                                aria-label={`Priority: ${priorityName}`}
                                className={cn(
                                    quietButton,
                                    priority !== "NONE" && "text-foreground",
                                )}
                            >
                                <FlagIcon
                                    aria-hidden="true"
                                    className={cn("size-4", look)}
                                />
                                {priority === "NONE"
                                    ? "Priority"
                                    : priorityName}
                            </Button>
                        }
                    />

                    <Button
                        type="submit"
                        size="sm"
                        disabled={!typed.trim()}
                        className="mr-0.5 ml-auto"
                    >
                        Add task
                    </Button>
                </div>
            )}
        </form>
    );
}

/** The due date that a new task needs for this view. */
function dueIn(view: ListView, today: string): Due | null {
    switch (view) {
        case "TODAY":
        case "SOON":
            return { date: today, time: null };
        case "UPCOMING":
            return { date: addDays(today, 1), time: null };
        default:
            return null;
    }
}

function isInView(view: ListView, due: Due | null, today: string) {
    switch (view) {
        case "TODAY":
            return due?.date === today;
        case "UPCOMING":
            return due !== null && due.date > today;
        case "SOON":
            // The dashboard has only the first tasks, so the user always gets an answer.
            return false;
        default:
            return true;
    }
}
