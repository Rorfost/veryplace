import { addressOf, type ItemKind, toItemKind } from "@/components/item-kinds";
import { describeBookmark } from "@/features/bookmarks/describe-bookmark";
import { nameOfMoment } from "@/lib/calendar-day";
import { countOf } from "@/lib/count-of";
import { fileSize } from "@/lib/file-size";
import { withoutScheme } from "@/lib/short-address";
import type { CollectionPreview, PlacedThing } from "./queries";

/** In the address of a thing. So its page knows the way back, and a new note knows where it goes. */
export const COLLECTION_PARAM = "collection";

/** @param collectionId without one, the page leads back to the list of its kind */
export const inCollection = (address: string, collectionId?: string) =>
    collectionId ? `${address}?${COLLECTION_PARAM}=${collectionId}` : address;

type Description = {
    kind: ItemKind;
    name: string;
    /** One line below the name. It can be empty. */
    details: string;
    href: string;
    /** A bookmark opens its website, and almost everything else has a page. */
    isWebsite: boolean;
};

/** Only their owner has a page for them. Everybody else opens their address, like a visitor. */
const PAGES_OF_THE_OWNER: ItemKind[] = ["link", "text"];

/**
 * @param today the day where the user is
 * @param isMine false in a collection of somebody else
 */
export function describeThing(
    thing: PlacedThing,
    collectionId: string,
    today: string,
    isMine: boolean,
): Description {
    const kind = toItemKind(thing.kind);
    const isWebsite =
        kind === "bookmark" || (!isMine && PAGES_OF_THE_OWNER.includes(kind));

    return {
        kind,
        name: thing.name ?? `Empty ${kind}`,
        details: detailsOf(thing, today),
        href: isWebsite
            ? thing.url!
            : inCollection(addressOf(kind, thing.id), collectionId),
        isWebsite,
    };
}

/** What visitors get of a thing. The owner gets more. */
type AnyThing = Pick<
    PlacedThing,
    "kind" | "name" | "text" | "url" | "file" | "task"
>;

/** One line about a thing. It can be empty. */
export function detailsOf(thing: AnyThing, today: string) {
    const { url, text, file, task } = thing;

    if (file) {
        return fileSize(file.sizeBytes);
    }

    if (task) {
        const due =
            task.dueDate &&
            nameOfMoment({ date: task.dueDate, time: task.dueTime }, today);

        return task.isDone ? "Done" : due ? `Due: ${due}` : (text ?? "");
    }

    if (thing.kind === "BOOKMARK") {
        return describeBookmark({ title: thing.name, url: url! }).site;
    }

    // The address of a short link says more than its name. A text shows how it starts, and with a
    // password only its address.
    return url && (thing.kind === "LINK" || !text)
        ? withoutScheme(url)
        : (text ?? "");
}

/** Such as "3 notes, 1 file". */
export function describeContent(things: CollectionPreview["things"]) {
    return things.length === 0
        ? "Empty"
        : things
              .map(({ kind, count }) => countOf(count, toItemKind(kind)))
              .join(", ");
}
