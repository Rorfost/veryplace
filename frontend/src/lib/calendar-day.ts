/*
 * A day and a time as people write them, such as "2027-01-31" and "18:30". They are the same in every
 * time zone, so they never move by some hours. For a moment from the backend, use "momentIn".
 */

/** A day, and a time only when it matters. */
export type DayAndTime = { date: string; time: string | null };

/** Which day and time it is at this moment in a time zone, such as "Asia/Kolkata". */
export function momentIn(timeZone: string, moment: string | number) {
    const date = new Date(moment);

    return {
        // In Swedish, a date looks like "2027-01-31".
        date: date.toLocaleDateString("sv-SE", { timeZone }),
        time: date.toLocaleTimeString("en-GB", {
            timeZone,
            timeStyle: "short",
        }),
    };
}

export function addDays(day: string, count: number) {
    const date = toDate(day);
    date.setUTCDate(date.getUTCDate() + count);

    return date.toISOString().slice(0, "2027-01-31".length);
}

/** The first Monday after a day. */
export function nextMonday(day: string) {
    const weekday = toDate(day).getUTCDay();

    return addDays(day, (8 - weekday) % 7 || 7);
}

/** Such as "Today", "Tomorrow", "Friday", "Fri 12 February" or "12 February 2028". */
export function nameOfDay(day: string, today: string) {
    const distance = daysBetween(today, day);

    switch (distance) {
        case -1:
            return "Yesterday";
        case 0:
            return "Today";
        case 1:
            return "Tomorrow";
    }

    // Without a date, only the days of the next week are clear.
    if (distance > 1 && distance < 7) {
        return format(day, { weekday: "long" });
    }

    // The year only helps when it is not this one.
    return day.slice(0, 4) === today.slice(0, 4)
        ? format(day, { weekday: "short", day: "numeric", month: "long" })
        : format(day, { day: "numeric", month: "long", year: "numeric" });
}

/** Such as "Tomorrow at 18:30", or only "Tomorrow". */
export function nameOfMoment({ date, time }: DayAndTime, today: string) {
    const day = nameOfDay(date, today);

    return time ? `${day} at ${time}` : day;
}

/** The same inside a sentence, such as "tomorrow at 18:30" or "Friday". */
export const inSentence = (name: string) =>
    name.replace(/^(Today|Tomorrow|Yesterday)/, (word) => word.toLowerCase());

/** Such as "Fri" or "Fri 12 Feb". */
export const shortDay = (day: string, withDate = false) =>
    format(day, {
        weekday: "short",
        ...(withDate && { day: "numeric", month: "short" }),
    });

/** For a screen reader, such as "Friday 12 February 2027". */
export const longDay = (day: string) =>
    format(day, {
        weekday: "long",
        day: "numeric",
        month: "long",
        year: "numeric",
    });

const toDate = (day: string) => new Date(`${day}T00:00:00Z`);

const daysBetween = (start: string, end: string) =>
    (toDate(end).getTime() - toDate(start).getTime()) / (24 * 60 * 60 * 1000);

const format = (day: string, options: Intl.DateTimeFormatOptions) =>
    toDate(day).toLocaleDateString("en-GB", { timeZone: "UTC", ...options });
