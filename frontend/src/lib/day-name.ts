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

/** The same inside a sentence, such as "today" or "23 January". */
export function toDayInSentence(date: string, now: number) {
    const day = toDayName(date, now);

    return day.charAt(0).toLowerCase() + day.slice(1);
}

/** Such as "today at 14:05" or "23 January at 14:05". */
export function toDayAndTime(date: string, now: number) {
    const time = new Date(date).toLocaleTimeString("en-GB", {
        timeStyle: "short",
    });

    return `${toDayInSentence(date, now)} at ${time}`;
}

/** When something stops. The time only helps on the last day, such as "today at 14:05". */
export function toEndInSentence(date: string, now: number) {
    const isToday = toDayName(date, now) === "Today";

    return isToday ? toDayAndTime(date, now) : toDayInSentence(date, now);
}
