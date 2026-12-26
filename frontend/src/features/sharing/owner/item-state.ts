import { countOf } from "@/lib/count-of";
import { toDayName } from "@/lib/day-name";
import type { Link } from "../links/queries";

/** What a link and a text have in common for their owner. */
export type SharedItem = Pick<
    Link,
    | "status"
    | "blockReason"
    | "expiresAt"
    | "maxOpens"
    | "openCount"
    | "createdAt"
>;

/** In a few words, how an item is now. "now" is in milliseconds. */
export function describeState(item: SharedItem, now: number) {
    switch (item.status) {
        case "ACTIVE":
            return item.expiresAt
                ? `Works until ${withSmallStart(toDayName(item.expiresAt, now))}`
                : `Created ${withSmallStart(toDayName(item.createdAt, now))}`;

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
export function describeOpens({ openCount, maxOpens }: SharedItem) {
    return maxOpens === null
        ? countOf(openCount, "open")
        : `${openCount.toLocaleString("en")} of ${countOf(maxOpens, "open")}`;
}

/** "Today" becomes "today" inside a sentence. */
function withSmallStart(day: string) {
    return day.charAt(0).toLowerCase() + day.slice(1);
}
