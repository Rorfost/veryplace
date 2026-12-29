import { useState } from "react";
import { Reorder } from "motion/react";
import { useTimeZone } from "@/features/account/time-zone/use-time-zone";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { momentIn } from "@/lib/calendar-day";
import { useMoveThing } from "../mutations";
import type { Collection } from "../queries";
import { ThingRow } from "./thing-row";

/** Everything in a collection, in the order of the user. */
export function ThingList({ collection }: { collection: Collection }) {
    const { id, things } = collection;
    const move = useMoveThing(id);
    const [now] = useState(Date.now);
    const today = momentIn(useTimeZone(), now).date;

    // Only while the user drags something. After that, the collection has the new order.
    const [dragged, setDragged] = useState<string[]>();
    const [announcement, setAnnouncement] = useState("");

    const saved = things.map(({ placeId }) => placeId);
    const order = dragged ?? saved;

    if (things.length === 0) {
        return (
            <NoItemsYet text="Nothing is in this collection yet. Paste a website, write a note or drop files in the box above. “Add” also has everything that you already have." />
        );
    }

    function drop(placeId: string) {
        if (dragged && dragged.indexOf(placeId) !== saved.indexOf(placeId)) {
            move.mutate({ placeId, order: dragged });
        }

        setDragged(undefined);
    }

    /** @param steps -1 for one place up, and 1 for one place down */
    function moveBy(placeId: string, steps: number) {
        const from = saved.indexOf(placeId);
        const to = from + steps;

        if (to < 0 || to >= saved.length) {
            return;
        }

        move.mutate({
            placeId,
            order: saved.toSpliced(from, 1).toSpliced(to, 0, placeId),
        });
        setAnnouncement(`Moved to place ${to + 1} of ${saved.length}`);
    }

    return (
        <>
            <Reorder.Group
                axis="y"
                values={order}
                onReorder={setDragged}
                className="-mx-3 flex flex-col"
            >
                {order.map((placeId) => {
                    const index = saved.indexOf(placeId);
                    const thing = things[index];

                    // It can be gone while the user drags another one.
                    return (
                        thing && (
                            <ThingRow
                                key={placeId}
                                thing={thing}
                                previous={things[index - 1]}
                                collectionId={id}
                                today={today}
                                isFirst={index === 0}
                                isLast={index === things.length - 1}
                                onMove={moveBy}
                                onDrop={drop}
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
