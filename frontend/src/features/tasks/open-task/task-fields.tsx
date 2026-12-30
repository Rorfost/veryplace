import { useIsMutating } from "@tanstack/react-query";
import { BellIcon, CalendarIcon, FlagIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { isMine } from "@/features/access/own-thing";
import { quietButton } from "@/features/groups/tag-picker";
import { momentIn, nameOfMoment } from "@/lib/calendar-day";
import { DuePicker } from "../fields/due-picker";
import { isOverdue } from "../fields/due-text";
import { PriorityMenu } from "../fields/priority-menu";
import { ReminderPicker } from "../fields/reminder-picker";
import { nameOfReminder, reminderPromise } from "../fields/reminder-text";
import { changeKey, useChangeTask } from "../mutations";
import { findPriority } from "../priorities";
import type { Task } from "../queries";

type TaskFieldsProps = {
    task: Task;
    /** The day where the user is. */
    today: string;
};

/** When a task is due, when we remind the user, and how important it is. */
export function TaskFields({ task, today }: TaskFieldsProps) {
    const change = useChangeTask(task.id);
    const { due, reminder, priority } = task;

    const dueName = due && nameOfMoment(due, today);
    const reminderName = reminder && nameOfReminder(reminder, due, today);
    const isLate = isOverdue(task, today);

    return (
        <>
            <DuePicker
                due={due}
                today={today}
                onChoose={(due) => change.mutate({ due })}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={
                            dueName
                                ? `Due: ${dueName}${isLate ? ", overdue" : ""}`
                                : "Add a due date"
                        }
                        className={cn(
                            quietButton,
                            due && "text-foreground",
                            isLate && "text-error",
                        )}
                    >
                        <CalendarIcon aria-hidden="true" className="size-4" />
                        {dueName ?? "Due date"}
                    </Button>
                }
            />

            {/* The emails go to the owner, so only the owner decides about them. */}
            {isMine(task.access) && (
                <>
                    <ReminderPicker
                        task={task}
                        onChoose={(reminder) => change.mutate({ reminder })}
                        trigger={
                            <Button
                                variant="ghost"
                                aria-label={
                                    reminderName
                                        ? `Reminder: ${reminderName}`
                                        : "Add a reminder"
                                }
                                className={cn(
                                    quietButton,
                                    reminder && "text-foreground",
                                )}
                            >
                                <BellIcon
                                    aria-hidden="true"
                                    className="size-4"
                                />
                                {reminderName ?? "Reminder"}
                            </Button>
                        }
                    />

                    <ReminderNote task={task} today={today} />
                </>
            )}

            <PriorityMenu
                chosen={priority}
                onChoose={(priority) => change.mutate({ priority })}
                trigger={
                    <Button
                        variant="ghost"
                        aria-label={`Priority: ${findPriority(priority).name}`}
                        className={cn(
                            quietButton,
                            priority !== "NONE" && "text-foreground",
                        )}
                    >
                        <FlagIcon
                            aria-hidden="true"
                            className={cn(
                                "size-4",
                                findPriority(priority).look,
                            )}
                        />
                        {priority === "NONE"
                            ? "Priority"
                            : `${findPriority(priority).name} priority`}
                    </Button>
                }
            />
        </>
    );
}

/** Says when the email comes, or why none comes. */
function ReminderNote({ task, today }: TaskFieldsProps) {
    const { id, reminder, doneAt } = task;
    const timeZone = useTimeZone();
    const isChanging = useIsMutating({ mutationKey: changeKey(id) }) > 0;

    // Only the backend knows the moment, and a done task needs no reminder.
    if (!reminder || doneAt || (isChanging && !reminder.comesAt)) {
        return null;
    }

    return (
        <p
            role="status"
            className="mb-1.5 pr-2.5 pl-8.5 text-sm text-pretty text-muted-foreground"
        >
            {reminder.comesAt
                ? reminderPromise(momentIn(timeZone, reminder.comesAt), today)
                : "This time has passed, so no more email comes."}
        </p>
    );
}
