import type { Collection, PlacedThing, Section } from "../queries";

/** The owner sees more about a thing than a visitor. */
type AnyThing = Pick<PlacedThing, "placeId" | "sectionId">;

/** One line on the page of a collection: a heading, or a thing. */
export type Row<Thing extends AnyThing = PlacedThing> = {
    id: string;
    section?: Section;
    thing?: Thing;
};

/** First the things without a section, then each heading with its things. */
export function toRows<Thing extends AnyThing>({
    sections,
    things,
}: {
    sections: Section[];
    things: Thing[];
}): Row<Thing>[] {
    const rowsIn = (sectionId: string | null): Row<Thing>[] =>
        things
            .filter((thing) => thing.sectionId === sectionId)
            .map((thing) => ({ id: thing.placeId, thing }));

    return [
        ...rowsIn(null),
        ...sections.flatMap((section) => [
            { id: section.id, section },
            ...rowsIn(section.id),
        ]),
    ];
}

/** The same rows, but each heading has its things. A gallery needs one grid for each of them. */
export function toGroups<Thing extends AnyThing>(rows: Row<Thing>[]) {
    const groups: { section?: Section; things: Row<Thing>[] }[] = [
        { things: [] },
    ];

    for (const row of rows) {
        if (row.section) {
            groups.push({ section: row.section, things: [] });
        } else {
            groups.at(-1)!.things.push(row);
        }
    }

    return groups;
}

/**
 * The things after one of them moved. A thing always belongs to the heading above it.
 *
 * @param after the row right before the new place. Without it, the thing moves to the start
 */
export function moveBehind(
    collection: Pick<Collection, "sections" | "things">,
    placeId: string,
    after: Row | undefined,
): PlacedThing[] {
    const rows = toRows(collection);
    const moved = rows.filter(({ id }) => id === placeId);
    const others = rows.filter(({ id }) => id !== placeId);
    const start = after ? others.findIndex(({ id }) => id === after.id) + 1 : 0;

    let sectionId: string | null = null;
    const things: PlacedThing[] = [];

    for (const { section, thing } of others.toSpliced(start, 0, ...moved)) {
        if (section) {
            sectionId = section.id;
        } else if (thing) {
            things.push({ ...thing, sectionId });
        }
    }

    return things;
}

/** The same for the API. */
export function toPlaceChange(after: Row | undefined) {
    return after?.thing
        ? { afterPlaceId: after.id }
        : { afterPlaceId: null, sectionId: after?.section?.id ?? null };
}
