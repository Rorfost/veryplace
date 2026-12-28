import { countOf } from "@/lib/count-of";

const ONE_DAY = 24 * 60 * 60 * 1000;

/** From this number on, the user should decide soon. */
const FEW_DAYS = 3;

/** How long the user can still restore an item, such as "12 days left". */
export function daysLeft(restoreUntil: string, now: number) {
    const days = Math.ceil((Date.parse(restoreUntil) - now) / ONE_DAY);

    return {
        text: days > 1 ? `${countOf(days, "day")} left` : "Last day",
        isSoon: days <= FEW_DAYS,
    };
}
