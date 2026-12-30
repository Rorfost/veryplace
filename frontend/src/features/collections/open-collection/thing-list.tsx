import { useState } from "react";
import { Reorder } from "motion/react";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { canEdit, isMine } from "@/features/access/own-thing";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { useWork } from "@/features/work/queries";
import { WorkSummary } from "@/features/work/work-summary";
import { momentIn } from "@/lib/calendar-day";
import { useMoveThing, useTickSteps } from "../mutations";
import type { Collection } from "../queries";
import { StepMark } from "../steps/step-mark";
import { type Row, toRows } from "./rows";
import { SectionRow } from "./section-row";
import { ThingRow } from "./thing-row";

/** Everything in a collection, in its order. */
export function ThingList({ collection }: { collection: Collection }) {
    const { id, hasSteps, tickedPlaceIds } = collection;
    const move = useMoveThing(id);
    const tick = useTickSteps(id);
    const [now] = useState(Date.now);
    const today = momentIn(useTimeZone(), now).date;
    const work = useWork({ collectionId: id }).data;

    /** The sections that show only their heading. */
    const [closed, setClosed] = useState<string[]>([]);
    // Only while the user drags something. After that, the collection has the new order.
    const [dragged, setDragged] = useState<string[]>();
    const [announcement, setAnnouncement] = useState("");

    const allRows = toRows(collection);
    const rows = allRows.filter(
        ({ thing }) => !thing?.sectionId || !closed.includes(thing.sectionId),
    );
    const saved = rows.map(({ id }) => id);
    const order = dragged ?? saved;
    const steps = allRows.flatMap(({ thing }) =>
        thing ? [thing.placeId] : [],
    );

    if (allRows.length === 0) {
        return (
            <NoItemsYet
                text={
                    canEdit(collection.access)
                        ? "Nothing is in this collection yet. Paste a website, write a note or drop files in the box above. “Add” also has everything that you already have."
                        : "Nothing is in this collection yet. You see new things as soon as somebody adds them."
                }
            />
        );
    }

    const findRow = (rowId: string | undefined) =>
        rows.find(({ id }) => id === rowId);

    function drop(placeId: string) {
        const index = dragged?.indexOf(placeId) ?? -1;

        if (dragged && index !== saved.indexOf(placeId)) {
            move.mutate({ placeId, after: findRow(dragged[index - 1]) });
        }

        setDragged(undefined);
    }

    /** @param steps -1 for one row up, and 1 for one row down */
    function moveBy(placeId: string, steps: number) {
        const others = rows.filter(({ id }) => id !== placeId);
        const to = saved.indexOf(placeId) + steps;

        if (to < 0 || to > others.length) {
            return;
        }

        const after = others[to - 1];
        move.mutate({ placeId, after });
        setAnnouncement(describePlace(after));
    }

    const toggle = (sectionId: string) =>
        setClosed((closed) =>
            closed.includes(sectionId)
                ? closed.filter((id) => id !== sectionId)
                : [...closed, sectionId],
        );

    return (
        <>
            <WorkSummary
                place={{ collectionId: id }}
                work={work}
                nameOf={(placeId) =>
                    collection.things.find((thing) => thing.placeId === placeId)
                        ?.name ?? "Without a name"
                }
                today={today}
                isOwner={isMine(collection.access)}
            />

            <Reorder.Group
                axis="y"
                values={order}
                onReorder={setDragged}
                className="-mx-3 flex flex-col"
            >
                {order.map((rowId) => {
                    const index = saved.indexOf(rowId);
                    // It can be gone while the user drags another one.
                    const { section, thing } = rows[index] ?? {};

                    if (section) {
                        return (
                            <SectionRow
                                key={rowId}
                                collection={collection}
                                section={section}
                                isOpen={!closed.includes(rowId)}
                                onToggle={() => toggle(rowId)}
                            />
                        );
                    }

                    return (
                        thing && (
                            <ThingRow
                                key={rowId}
                                thing={thing}
                                collection={collection}
                                work={work}
                                today={today}
                                isFirst={index === 0}
                                isLast={index === rows.length - 1}
                                onMove={moveBy}
                                onDrop={drop}
                                renderStep={
                                    hasSteps
                                        ? (name) => (
                                              <StepMark
                                                  number={
                                                      steps.indexOf(rowId) + 1
                                                  }
                                                  name={name}
                                                  isTicked={tickedPlaceIds.includes(
                                                      rowId,
                                                  )}
                                                  onChange={(isTicked) =>
                                                      tick.mutate({
                                                          placeId: rowId,
                                                          isTicked,
                                                      })
                                                  }
                                              />
                                          )
                                        : undefined
                                }
                            />
                        )
                    );
                })}
            </Reorder.Group>

            <p role="status" className="sr-only">
                {announcement}
            </p>
        </>
    );
}

/** For somebody who cannot see where the thing went. */
function describePlace(after: Row | undefined) {
    if (!after) {
        return "Moved to the start";
    }

    return after.section
        ? `Moved to the start of ${after.section.title}`
        : `Moved below ${after.thing?.name ?? "the next thing"}`;
}
