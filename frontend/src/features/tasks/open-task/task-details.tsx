import { useRef } from "react";
import { XIcon } from "lucide-react";
import { SaveStatus } from "@/components/save-status";
import { TitleInput } from "@/components/title-input";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { isMine } from "@/features/access/own-thing";
import { SharedBy } from "@/features/access/shared-by";
import { ThingCollections } from "@/features/collections/add-to-collection-button";
import { BackInToolbar } from "@/features/collections/back-to-collection";
import { TagPicker } from "@/features/groups/tag-picker";
import { momentIn } from "@/lib/calendar-day";
import { toDayAndTime } from "@/lib/day-name";
import { useChangeTask } from "../mutations";
import type { Task } from "../queries";
import { TaskCheckbox } from "../task-checkbox";
import { openPlace, PlaceLink } from "../tasks-address";
import { TaskActions } from "./task-actions";
import { TaskFields } from "./task-fields";
import { useTaskText } from "./use-task-text";

/** The same limit as in the backend. */
const MAX_DESCRIPTION = 5000;

type TaskDetailsProps = {
    task: Task;
    /** When the task arrived, in milliseconds. */
    now: number;
};

/** Everything about one task. All changes save by themselves. */
export function TaskDetails({ task, now }: TaskDetailsProps) {
    const change = useChangeTask(task.id);
    const text = useTaskText(task);
    const isOwner = isMine(task.access);
    const today = momentIn(useTimeZone(), now).date;
    const description = useRef<HTMLTextAreaElement>(null);

    return (
        <>
            <div className="sticky top-0 z-20 flex items-center border-b bg-card px-2 lg:px-3 lg:py-1.5">
                <BackInToolbar PlaceLink={PlaceLink} isFromOthers={!isOwner}>
                    Tasks
                </BackInToolbar>

                <div className="ml-auto flex min-h-11 items-center lg:ml-0 lg:w-full">
                    <SaveStatus status={text.status} />

                    <div className="flex items-center lg:ml-auto">
                        {isOwner && (
                            <TaskActions
                                taskId={task.id}
                                onDelete={text.saveNow}
                            />
                        )}

                        <Button
                            variant="ghost"
                            size="icon"
                            aria-label="Close"
                            title="Close"
                            className="text-muted-foreground max-lg:hidden pointer-fine:size-9"
                            onClick={() => openPlace(undefined)}
                        >
                            <XIcon aria-hidden="true" />
                        </Button>
                    </div>
                </div>
            </div>

            <div
                onFocus={text.startWriting}
                onBlur={text.stopWriting}
                className="flex flex-1 flex-col px-5 pt-6 pb-10 md:px-8 lg:px-6"
            >
                <div className="flex items-start gap-3">
                    <TaskCheckbox task={task} className="mt-0.5 md:mt-1" />

                    <div className="min-w-0 flex-1">
                        <TitleInput
                            value={text.title}
                            onChange={(title) => text.write({ title })}
                            onContinue={() => description.current?.focus()}
                            placeholder="What do you want to do?"
                            className="text-xl md:text-2xl"
                        />
                    </div>
                </div>

                <div className="mt-4 -ml-2.5 flex flex-col items-start">
                    <TaskFields task={task} today={today} />
                    {isOwner && (
                        <>
                            <ThingCollections
                                thing={{ kind: "TASK", id: task.id }}
                            />
                            <TagPicker
                                tagIds={task.tagIds}
                                onChoose={(tagIds) => change.mutate({ tagIds })}
                            />
                        </>
                    )}
                </div>

                {!isOwner && (
                    <div className="mt-3 text-sm">
                        <SharedBy
                            access={task.access}
                            thing={{
                                kind: "TASK",
                                itemId: task.id,
                                name: task.title,
                            }}
                        />
                    </div>
                )}

                <Textarea
                    ref={description}
                    dir="auto"
                    aria-label="Details"
                    placeholder="Add details"
                    maxLength={MAX_DESCRIPTION}
                    value={text.description}
                    onChange={({ target }) =>
                        text.write({ description: target.value })
                    }
                    className="mt-4 field-sizing-content"
                />

                <p className="mt-4 text-sm text-muted-foreground">
                    {task.doneAt
                        ? `Done ${toDayAndTime(task.doneAt, now)}`
                        : `Added ${toDayAndTime(task.createdAt, now)}`}
                </p>
            </div>
        </>
    );
}
