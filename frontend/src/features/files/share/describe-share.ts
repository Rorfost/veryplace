import { describeOpens } from "@/features/sharing/owner/item-state";
import type { FileShare } from "../queries";

/** Who can get a file now, in a few words. */
export function describeShare(share: FileShare | null) {
    switch (share?.status) {
        case undefined:
            return "Only you can see it";

        case "ACTIVE":
            return `Shared, ${describeOpens(share, "download")}`;

        case "NOT_OPEN_YET":
            return "Link is not open yet";

        case "TURNED_OFF":
            return "Link turned off";

        case "EXPIRED":
            return "Link expired";

        case "USED_UP":
            return "Link used up";

        case "BLOCKED":
            return "Link blocked by VeryPlace";
    }
}
