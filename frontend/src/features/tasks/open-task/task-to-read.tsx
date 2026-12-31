import { CalendarIcon, CircleCheckIcon, FlagIcon, XIcon } from "lucide-react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { SharedBy } from "@/features/access/shared-by";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { BackInToolbar } from "@/features/collections/back-to-collection";
import { momentIn, nameOfMoment } from "@/lib/calendar-day";
import { toDayAndTime } from "@/lib/day-name";
import { isOverdue } from "../fields/due-text";
import { findPriority } from "../priorities";
import type { Task } from "../queries";
import { openPlace, PlaceLink } from "../tasks-address";

type TaskToReadProps = {
    task: Task;
    /** When the task arrived, in milliseconds. */
    now: number;
};

/** A task of somebody else, for a person who can only view it. */
export function TaskToRead({ task, now }: TaskToReadProps) {
    const { title, description, due, priority, doneAt, access } = task;
    const today = momentIn(useTimeZone(), now).date;

    return (
        <>
            <div className="sticky top-0 z-20 flex min-h-13 items-center border-b bg-card px-2 lg:px-3">
                <BackInToolbar PlaceLink={PlaceLink} isFromOthers>
                    Tasks
                </BackInToolbar>

                <Button
                    variant="ghost"
                    size="icon"
                    aria-label="Close"
                    title="Close"
                    className="ml-auto text-muted-foreground max-lg:hidden pointer-fine:size-9"
                    onClick={() => openPlace(undefined)}
                >
                    <XIcon aria-hidden="true" />
                </Button>
            </div>

            <article className="flex flex-1 flex-col gap-4 px-5 pt-6 pb-10 md:px-8 lg:px-6">
                <h2
                    dir="auto"
                    className={cn(
                        "font-display text-xl font-bold tracking-tight wrap-anywhere md:text-2xl",
                        doneAt && "text-muted-foreground line-through",
                    )}
                >
                    {title}
                </h2>

                <ul className="flex flex-col gap-2 [&_svg]:size-4 [&>li]:flex [&>li]:items-center [&>li]:gap-2">
                    {doneAt && (
                        <li>
                            <CircleCheckIcon aria-hidden="true" />
                            Done {toDayAndTime(doneAt, now)}
                        </li>
                    )}
                    {due && (
                        <li
                            className={cn(
                                isOverdue(task, today) && "text-error",
                            )}
                        >
                            <CalendarIcon aria-hidden="true" />
                            Due: {nameOfMoment(due, today)}
                        </li>
                    )}
                    {priority !== "NONE" && (
                        <li>
                            <FlagIcon
                                aria-hidden="true"
                                className={findPriority(priority).look}
                            />
                            {findPriority(priority).name} priority
                        </li>
                    )}
                </ul>

                {description && (
                    <p
                        dir="auto"
                        className="max-w-prose wrap-anywhere whitespace-pre-line"
                    >
                        {description}
                    </p>
                )}

                <div className="text-sm">
                    <SharedBy
                        access={access}
                        thing={{
                            kind: "TASK",
                            itemId: task.id,
                            name: task.title,
                        }}
                    />
                </div>
            </article>
        </>
    );
}
