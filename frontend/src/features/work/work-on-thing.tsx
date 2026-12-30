import { useState } from "react";
import { cn } from "cn";
import {
    CheckIcon,
    ClockIcon,
    EllipsisIcon,
    HandIcon,
    Undo2Icon,
} from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { UserTile } from "@/components/user-tile";
import { Button } from "@/components/ui/button";
import { Menu, MenuContent, MenuItem, MenuTrigger } from "@/components/ui/menu";
import { toast } from "@/components/ui/toast";
import type { CollectionPlace } from "@/features/collections/collection-place";
import { LogInToTakePart } from "@/features/wanted-tap/log-in-to-take-part";
import { rememberTap } from "@/features/wanted-tap/wanted-tap";
import { inSentence, nameOfDay } from "@/lib/calendar-day";
import { NotFinishedDialog } from "./not-finished-dialog";
import {
    useChangeMyWork,
    useManageWork,
    useTake,
    type Work,
    type Worker,
} from "./queries";
import { ReminderDialog } from "./reminder-dialog";
import {
    isLate,
    isSecret,
    nameOfWorker,
    placesLeft,
    whoHasIt,
} from "./work-words";

type WorkOnThingProps = {
    place: CollectionPlace;
    work: Work;
    placeId: string;
    /** The name of the thing, for a screen reader. */
    name: string;
    today: string;
};

/** Below a thing: who takes it, until when, and the button to take it. */
export function WorkOnThing({
    place,
    work,
    placeId,
    name,
    today,
}: WorkOnThingProps) {
    const take = useTake(place);
    const [needsLogin, setNeedsLogin] = useState(false);
    const thing = work.places.find((other) => other.placeId === placeId);

    if (!thing) {
        return null;
    }

    const { workers, untilDay, isDone } = thing;
    const mine = workers.find(({ isMe }) => isMe);
    const others = workers.filter(({ isMe }) => !isMe);
    const who = whoHasIt(thing);
    const left = placesLeft(thing);
    // Without a login, the button is there too. The login comes after the tap.
    const canTake =
        work.taking !== "OFF" &&
        (work.canTake || work.isHidden) &&
        !mine &&
        !isDone &&
        left !== 0;

    if (!who && !untilDay && !canTake) {
        return null;
    }

    function takeIt() {
        if (work.isHidden && "visitKey" in place) {
            rememberTap({ kind: "take", visitKey: place.visitKey, placeId });
            setNeedsLogin(true);
            return;
        }

        take.mutate(placeId, { onError: showProblem });
    }

    return (
        <div className="relative z-10 mt-1.5 flex w-fit max-w-full flex-col items-start gap-2">
            {(who || untilDay) && (
                <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">
                    {who && (
                        <span className="flex min-w-0 items-center gap-1.5">
                            {others.length > 0 && (
                                <span
                                    aria-hidden="true"
                                    className="flex shrink-0 -space-x-1.5"
                                >
                                    {others.slice(0, 3).map((worker) => (
                                        <UserTile
                                            key={worker.id}
                                            name={nameOfWorker(worker)}
                                            photoUrl={worker.person?.photoUrl}
                                            className="size-6 rounded-md border border-background text-xs"
                                        />
                                    ))}
                                </span>
                            )}
                            <span className="min-w-0 wrap-anywhere first-letter:uppercase">
                                {who}
                            </span>
                        </span>
                    )}
                    {untilDay && !isDone && (
                        <span
                            className={cn(
                                "flex items-center gap-1",
                                isLate(thing, today) && "text-error",
                            )}
                        >
                            <ClockIcon
                                aria-hidden="true"
                                className="size-3.5"
                            />
                            {isLate(thing, today) ? "Late, was for " : "Until "}
                            {inSentence(nameOfDay(untilDay, today))}
                        </span>
                    )}
                    {isDone && (
                        <span className="flex items-center gap-1 font-medium text-foreground">
                            <CheckIcon
                                aria-hidden="true"
                                className="size-3.5"
                            />
                            Done
                        </span>
                    )}
                </p>
            )}

            {workers.map((worker) => (
                <WorkerWords key={worker.id} worker={worker} />
            ))}

            {canTake && (
                <Button
                    variant="outline"
                    size="sm"
                    loading={take.isPending}
                    aria-label={`I’ll take this: ${name}`}
                    onClick={takeIt}
                >
                    <HandIcon aria-hidden="true" />
                    I’ll take this
                </Button>
            )}

            {mine && (
                <MyPart worker={mine} name={name} isSecret={isSecret(work)} />
            )}

            {"collectionId" in place && work.canManage && !isSecret(work) && (
                <Checks
                    collectionId={place.collectionId}
                    workers={others}
                    name={name}
                />
            )}

            <LogInToTakePart
                isOpen={needsLogin}
                onClose={() => setNeedsLogin(false)}
                title="Log in, so everybody knows who takes it"
            />
        </div>
    );
}

/** The short sentence that came with it, and what is still missing. */
function WorkerWords({ worker }: { worker: Worker }) {
    const { note, answer, state } = worker;

    return (
        <>
            {note && (
                <p
                    dir="auto"
                    className="max-w-prose border-l-2 pl-2.5 text-sm wrap-anywhere"
                >
                    {note}
                </p>
            )}
            {answer && state === "TAKEN" && (
                <p
                    dir="auto"
                    className="max-w-prose border-l-2 border-primary pl-2.5 text-sm wrap-anywhere"
                >
                    <span className="font-medium">Not finished yet: </span>
                    {answer}
                </p>
            )}
        </>
    );
}

type MyPartProps = { worker: Worker; name: string; isSecret: boolean };

/** What I can do with something that I took. */
function MyPart({ worker, name, isSecret }: MyPartProps) {
    const { finish, giveBack } = useChangeMyWork();
    const [isReminding, setIsReminding] = useState(false);
    const isOpen = worker.state === "TAKEN";

    const change = (isDone: boolean) =>
        finish.mutate({ workId: worker.id, isDone }, { onError: showProblem });

    return (
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
            {worker.state === "WAITING" && (
                <p className="text-sm text-muted-foreground">
                    You finished it. The owner looks at it first.
                </p>
            )}

            {isOpen ? (
                <Button
                    variant="outline"
                    size="sm"
                    loading={finish.isPending}
                    aria-label={`Done: ${name}`}
                    onClick={() => change(true)}
                >
                    <CheckIcon aria-hidden="true" />
                    {isSecret ? "I have it" : "Done"}
                </Button>
            ) : (
                <Button
                    variant="ghost"
                    size="sm"
                    loading={finish.isPending}
                    onClick={() => change(false)}
                    className="-ml-3 text-muted-foreground"
                >
                    <Undo2Icon aria-hidden="true" />
                    Not done yet
                </Button>
            )}

            {isOpen && (
                <Menu>
                    <MenuTrigger
                        aria-label={`More for your part of ${name}`}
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
                    <MenuContent>
                        <MenuItem
                            disabled={giveBack.isPending}
                            onClick={() =>
                                giveBack.mutate(worker.id, {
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
                        <MenuItem onClick={() => setIsReminding(true)}>
                            <ClockIcon aria-hidden="true" />
                            Remind me
                        </MenuItem>
                    </MenuContent>
                </Menu>
            )}

            <ReminderDialog
                workId={worker.id}
                remindAt={null}
                isOpen={isReminding}
                onClose={() => setIsReminding(false)}
            />
        </div>
    );
}

type ChecksProps = { collectionId: string; workers: Worker[]; name: string };

/** When the owner checks the work: it is fine, or something is missing. */
function Checks({ collectionId, workers, name }: ChecksProps) {
    const { change } = useManageWork(collectionId);
    const [notFinished, setNotFinished] = useState<Worker>();

    return (
        <>
            {workers
                .filter(({ state }) => state === "WAITING")
                .map((worker) => (
                    <div
                        key={worker.id}
                        className="flex flex-wrap items-center gap-2"
                    >
                        <span className="text-sm font-medium wrap-anywhere first-letter:uppercase">
                            {nameOfWorker(worker)} finished it.
                        </span>
                        <Button
                            size="sm"
                            loading={change.isPending}
                            aria-label={`${name} is fine`}
                            onClick={() =>
                                change.mutate(
                                    { workId: worker.id, isDone: true },
                                    { onError: showProblem },
                                )
                            }
                        >
                            <CheckIcon aria-hidden="true" />
                            It is fine
                        </Button>
                        <Button
                            variant="outline"
                            size="sm"
                            onClick={() => setNotFinished(worker)}
                        >
                            Something is missing
                        </Button>
                    </div>
                ))}

            <NotFinishedDialog
                collectionId={collectionId}
                worker={notFinished}
                onClose={() => setNotFinished(undefined)}
            />
        </>
    );
}
