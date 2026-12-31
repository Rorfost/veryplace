import { useState } from "react";
import { cn } from "cn";
import { BellIcon, EllipsisIcon, Undo2Icon } from "lucide-react";
import { RowLink } from "@/components/row-link";
import { showProblem } from "@/components/show-problem";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import { DoneBox } from "@/features/tasks/task-checkbox";
import { nameOfDay } from "@/lib/calendar-day";
import { toDayAndTime } from "@/lib/day-name";
import { type MyWork, useChangeMyWork } from "./queries";
import { ReminderDialog } from "./reminder-dialog";

type GivenRowProps = {
    item: MyWork;
    today: string;
    /** Only the name, the day and the box, for the dashboard. */
    isShort?: boolean;
};

/** One thing that this person has to do in a collection. The name opens the collection. */
export function GivenRow({ item, today, isShort = false }: GivenRowProps) {
    const { finish, giveBack } = useChangeMyWork();
    const [isReminding, setIsReminding] = useState(false);
    const [now] = useState(Date.now);
    const { id, untilDay, isDone, state, givenBy, collectionOwner } = item;
    const name = item.name ?? "Without a name";
    // The person sees the click at once.
    const isDoneNow = finish.isPending
        ? finish.variables.isDone
        : isDone || state === "WAITING";
    const isLate = !isDoneNow && untilDay !== null && untilDay < today;
    const from = givenBy ?? collectionOwner;

    return (
        <li className="relative flex items-start gap-3 rounded-lg px-3 py-2.5 transition-colors duration-150 hover:bg-muted/60 motion-reduce:transition-none">
            <DoneBox
                title={name}
                isDone={isDoneNow}
                onChange={(isDone) =>
                    finish.mutate(
                        { workId: id, isDone },
                        { onError: showProblem },
                    )
                }
                className="z-10 mt-0.5"
            />

            <div className="min-w-0 flex-1">
                <RowLink href={item.path}>
                    <span
                        dir="auto"
                        className={cn(
                            "line-clamp-2",
                            isDoneNow && "text-muted-foreground line-through",
                        )}
                    >
                        {name}
                    </span>
                </RowLink>
                <p className="flex flex-wrap gap-x-4 text-sm text-muted-foreground">
                    {untilDay && !isDoneNow && (
                        <span className={cn(isLate && "text-error")}>
                            {isLate && "Late: "}
                            {nameOfDay(untilDay, today)}
                        </span>
                    )}
                    <span className="min-w-0 wrap-anywhere">
                        In {item.collectionName}
                        {from && `, from ${from.name}`}
                    </span>
                    {state === "WAITING" && <span>Waits for a look</span>}
                </p>

                {!isShort && (
                    <>
                        {item.note && (
                            <p dir="auto" className="mt-1 wrap-anywhere">
                                {item.note}
                            </p>
                        )}
                        {item.answer && !isDoneNow && (
                            <p dir="auto" className="mt-1 wrap-anywhere">
                                <span className="font-medium">
                                    Not finished yet:{" "}
                                </span>
                                {item.answer}
                            </p>
                        )}
                        {item.remindAt && (
                            <p className="mt-1 flex items-center gap-1.5 text-sm text-muted-foreground">
                                <BellIcon
                                    aria-hidden="true"
                                    className="size-3.5"
                                />
                                Reminder {toDayAndTime(item.remindAt, now)}
                            </p>
                        )}
                    </>
                )}
            </div>

            {!isShort && !isDoneNow && (
                <div className="relative z-10 -my-0.5 -mr-2 shrink-0">
                    <Menu>
                        <MenuTrigger
                            aria-label={`More for ${name}`}
                            title="More"
                            render={
                                <Button
                                    variant="ghost"
                                    size="icon"
                                    className="text-muted-foreground"
                                />
                            }
                        >
                            <EllipsisIcon aria-hidden="true" />
                        </MenuTrigger>
                        <MenuContent align="end">
                            <MenuItem onClick={() => setIsReminding(true)}>
                                <BellIcon aria-hidden="true" />
                                Remind me
                            </MenuItem>
                            <MenuItem
                                disabled={giveBack.isPending}
                                onClick={() =>
                                    giveBack.mutate(id, {
                                        onSuccess: () =>
                                            toast.add({
                                                type: "success",
                                                title: "It is free for somebody else again",
                                            }),
                                        onError: showProblem,
                                    })
                                }
                            >
                                <Undo2Icon aria-hidden="true" />I can’t do it
                            </MenuItem>
                        </MenuContent>
                    </Menu>
                    <ReminderDialog
                        key={item.remindAt}
                        workId={id}
                        remindAt={item.remindAt}
                        isOpen={isReminding}
                        onClose={() => setIsReminding(false)}
                    />
                </div>
            )}
        </li>
    );
}
