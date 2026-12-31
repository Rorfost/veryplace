import { useState } from "react";
import { cn } from "cn";
import { CheckIcon, XIcon } from "lucide-react";
import { showProblem } from "@/components/show-problem";
import { UserTile } from "@/components/user-tile";
import { Button } from "@/components/ui/button";
import { Checkbox } from "@/components/ui/checkbox";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    Dialog,
    DialogContent,
    DialogHeader,
    DialogTitle,
} from "@/components/ui/dialog";
import type { CollectionPlace } from "@/features/collections/collection-place";
import { inSentence, nameOfDay } from "@/lib/calendar-day";
import { countOf } from "@/lib/count-of";
import { GiveDialog } from "./give-dialog";
import {
    useManageWork,
    type Work,
    type Worker,
    type WorkPlace,
} from "./queries";
import { isLate, nameOfWorker, placesLeft } from "./work-words";

type WhoDoesWhatProps = {
    place: CollectionPlace;
    work: Work;
    nameOf: (placeId: string) => string;
    today: string;
    isOpen: boolean;
    onClose: () => void;
};

type View = "people" | "state";

/** Everything at one place: what nobody has yet, and what each person does. */
export function WhoDoesWhat({ isOpen, onClose, ...props }: WhoDoesWhatProps) {
    return (
        <Dialog open={isOpen} onOpenChange={(open) => !open && onClose()}>
            <DialogContent className="max-w-lg">
                <DialogHeader>
                    <DialogTitle>Who does what</DialogTitle>
                </DialogHeader>
                <Overview {...props} />
            </DialogContent>
        </Dialog>
    );
}

type Part = { place: WorkPlace; worker: Worker };

type OverviewProps = Omit<WhoDoesWhatProps, "isOpen" | "onClose">;

function Overview({ place, work, nameOf, today }: OverviewProps) {
    const [view, setView] = useState<View>("people");
    const [chosen, setChosen] = useState<string[]>([]);
    const [isGiving, setIsGiving] = useState(false);
    const collectionId = "collectionId" in place ? place.collectionId : null;
    const canGive = work.canManage && collectionId !== null;

    const open = work.places.filter(
        (thing) => !thing.isDone && placesLeft(thing) !== 0,
    );
    const parts: Part[] = work.places.flatMap((place) =>
        place.workers.map((worker) => ({ place, worker })),
    );
    const groups =
        view === "people" ? groupByPerson(parts) : groupByState(parts);
    // Somebody else can take a thing while this window is open.
    const stillOpen = chosen.filter((id) =>
        open.some(({ placeId }) => placeId === id),
    );

    return (
        <div className="flex flex-col gap-5">
            <ChoiceGroup<View>
                aria-label="Order"
                options={[
                    { value: "people", label: "By person" },
                    { value: "state", label: "By progress" },
                ]}
                value={view}
                onValueChange={setView}
            />

            {open.length > 0 && (
                <section>
                    <h3 className="font-semibold">Nobody has it yet</h3>
                    <ul className="mt-1">
                        {open.map((thing) => {
                            const { placeId } = thing;
                            const name = nameOf(placeId);

                            return (
                                <li
                                    key={placeId}
                                    className="flex min-h-11 items-center gap-3 py-1"
                                >
                                    {canGive && (
                                        <Checkbox
                                            aria-label={`Choose ${name}`}
                                            checked={chosen.includes(placeId)}
                                            onCheckedChange={(isOn) =>
                                                setChosen(
                                                    isOn
                                                        ? [...chosen, placeId]
                                                        : chosen.filter(
                                                              (id) =>
                                                                  id !==
                                                                  placeId,
                                                          ),
                                                )
                                            }
                                            className="relative after:absolute after:-inset-2.5"
                                        />
                                    )}
                                    <Line
                                        name={name}
                                        place={thing}
                                        today={today}
                                    />
                                </li>
                            );
                        })}
                    </ul>
                    {canGive && (
                        <Button
                            variant="outline"
                            size="sm"
                            disabled={stillOpen.length === 0}
                            onClick={() => setIsGiving(true)}
                            className="mt-2"
                        >
                            {stillOpen.length === 0
                                ? "Choose things to give"
                                : `Give ${countOf(stillOpen.length, "thing")} to…`}
                        </Button>
                    )}
                </section>
            )}

            {groups.map(({ id, title, worker, parts }) => (
                <section key={id}>
                    <h3 className="flex items-center gap-2 font-semibold">
                        {worker && (
                            <UserTile
                                name={
                                    worker.isMe ? "You" : nameOfWorker(worker)
                                }
                                photoUrl={worker.person?.photoUrl}
                                className="size-6 rounded-md text-xs"
                            />
                        )}
                        <span className="min-w-0 wrap-anywhere">{title}</span>
                    </h3>
                    <ul className="mt-1">
                        {parts.map(({ place: thing, worker: who }) => (
                            <li
                                key={who.id}
                                className="flex min-h-11 items-center gap-3 py-1"
                            >
                                <CheckIcon
                                    aria-label={
                                        who.state === "DONE"
                                            ? "Done"
                                            : "Not done"
                                    }
                                    className={cn(
                                        "size-4 shrink-0",
                                        who.state !== "DONE" && "opacity-20",
                                    )}
                                />
                                <Line
                                    name={nameOf(thing.placeId)}
                                    place={thing}
                                    today={today}
                                    who={
                                        view === "state"
                                            ? nameOfWorker(who)
                                            : undefined
                                    }
                                    isDone={who.state === "DONE"}
                                    isWaiting={who.state === "WAITING"}
                                />
                                {canGive && !who.isMe && (
                                    <TakeAway
                                        collectionId={collectionId}
                                        worker={who}
                                        name={nameOf(thing.placeId)}
                                    />
                                )}
                            </li>
                        ))}
                    </ul>
                </section>
            ))}

            {canGive && (
                <GiveDialog
                    collectionId={collectionId}
                    people={work.people}
                    placeIds={stillOpen}
                    what={countOf(stillOpen.length, "thing")}
                    isOpen={isGiving}
                    onClose={() => setIsGiving(false)}
                    onGiven={() => setChosen([])}
                />
            )}
        </div>
    );
}

type Group = { id: string; title: string; worker?: Worker; parts: Part[] };

/** The own part is first. */
function groupByPerson(parts: Part[]): Group[] {
    const groups = new Map<string, Group>();

    for (const part of parts) {
        const { worker } = part;
        const id = worker.isMe
            ? "me"
            : (worker.person?.username ?? worker.person?.name ?? "gone");
        const group = groups.get(id) ?? {
            id,
            title: worker.isMe
                ? "You"
                : (worker.person?.name ?? "Somebody who left"),
            worker,
            parts: [],
        };
        groups.set(id, { ...group, parts: [...group.parts, part] });
    }

    return [...groups.values()].toSorted(
        (a, b) => Number(b.id === "me") - Number(a.id === "me"),
    );
}

const groupByState = (parts: Part[]): Group[] =>
    [
        { id: "TAKEN", title: "Somebody is on it" },
        { id: "WAITING", title: "Waits for a look" },
        { id: "DONE", title: "Done" },
    ]
        .map((group) => ({
            ...group,
            parts: parts.filter(({ worker }) => worker.state === group.id),
        }))
        .filter(({ parts }) => parts.length > 0);

type LineProps = {
    name: string;
    place: WorkPlace;
    today: string;
    who?: string;
    isDone?: boolean;
    isWaiting?: boolean;
};

function Line({ name, place, today, who, isDone, isWaiting }: LineProps) {
    const { untilDay, places } = place;
    const left = placesLeft(place);
    const late = !isDone && isLate(place, today);

    const details = [
        who,
        isWaiting && "waits for a look",
        !who && !isDone && places > 1 && left && `${left} of ${places} free`,
        untilDay &&
            !isDone &&
            `${late ? "late, was for" : "until"} ${inSentence(nameOfDay(untilDay, today))}`,
    ].filter(Boolean);

    return (
        <div className="min-w-0 flex-1">
            <p dir="auto" className="wrap-anywhere">
                {name}
            </p>
            {details.length > 0 && (
                <p
                    className={cn(
                        "text-sm text-muted-foreground first-letter:uppercase",
                        late && "text-error",
                    )}
                >
                    {details.join(", ")}
                </p>
            )}
        </div>
    );
}

type TakeAwayProps = { collectionId: string; worker: Worker; name: string };

function TakeAway({ collectionId, worker, name }: TakeAwayProps) {
    const { takeAway } = useManageWork(collectionId);

    return (
        <Button
            variant="ghost"
            size="icon"
            aria-label={`Take ${name} away from ${nameOfWorker(worker)}`}
            title="Take it away"
            loading={takeAway.isPending}
            onClick={() => takeAway.mutate(worker.id, { onError: showProblem })}
            className="-mr-2 shrink-0 text-muted-foreground"
        >
            <XIcon aria-hidden="true" />
        </Button>
    );
}
