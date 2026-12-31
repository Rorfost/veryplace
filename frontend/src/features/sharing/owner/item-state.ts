import { countOf } from "@/lib/count-of";
import { toDayAndTime, toDayInSentence, toEndInSentence } from "@/lib/day-name";
import type { Link } from "../links/queries";

/** What a link and a text have in common for their owner. */
export type SharedItem = Pick<
    Link,
    | "status"
    | "blockReason"
    | "opensAt"
    | "expiresAt"
    | "maxOpens"
    | "openCount"
    | "createdAt"
>;

/** What the numbers and the limit count. People open a link or a text, and they download a file. */
export type Counted = "open" | "download";

/** For a title or a label. */
export const countedTitles: Record<Counted, string> = {
    open: "Opens",
    download: "Downloads",
};

/** In a few words, how an item is now. "now" is in milliseconds. */
export function describeState(item: SharedItem, now: number) {
    switch (item.status) {
        case "ACTIVE":
            return item.expiresAt
                ? `Works until ${toEndInSentence(item.expiresAt, now)}`
                : `Created ${toDayInSentence(item.createdAt, now)}`;

        case "NOT_OPEN_YET":
            return `Opens ${toDayAndTime(item.opensAt ?? "", now)}`;

        case "TURNED_OFF":
            return "Turned off";

        case "EXPIRED":
            return "Expired";

        case "USED_UP":
            return "Used up";

        case "BLOCKED":
            return "Blocked by VeryPlace";
    }
}

/** Such as "12 opens", or "3 of 10 opens" with a limit. */
export function describeOpens(
    { openCount, maxOpens }: Pick<SharedItem, "openCount" | "maxOpens">,
    counted: Counted = "open",
) {
    return maxOpens === null
        ? countOf(openCount, counted)
        : `${openCount.toLocaleString("en")} of ${countOf(maxOpens, counted)}`;
}
