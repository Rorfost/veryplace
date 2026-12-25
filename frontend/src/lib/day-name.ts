import { toLongDate } from "./long-date";

/** Such as "Today", "Yesterday", "23 January" or "30 December 2026", in the time zone of the user. */
export function toDayName(date: string, now: number) {
    const day = new Date(date);
    const today = new Date(now);
    const yesterday = new Date(now);
    yesterday.setDate(today.getDate() - 1);

    if (day.toDateString() === today.toDateString()) {
        return "Today";
    }

    if (day.toDateString() === yesterday.toDateString()) {
        return "Yesterday";
    }

    // The year only helps when it is not this one.
    return day.getFullYear() === today.getFullYear()
        ? day.toLocaleDateString("en-GB", { day: "numeric", month: "long" })
        : toLongDate(date);
}
