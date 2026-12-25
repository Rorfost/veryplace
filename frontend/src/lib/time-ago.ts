const format = new Intl.RelativeTimeFormat("en");

const MINUTE = 60 * 1000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

/** Such as "2 hours ago". "now" is in milliseconds, for example when the data arrived. */
export function timeAgo(date: string, now: number) {
    const past = now - Date.parse(date);

    // Also when the clock of the device is a little slow.
    if (past < MINUTE) {
        return "just now";
    }

    if (past < HOUR) {
        return format.format(-Math.floor(past / MINUTE), "minute");
    }

    if (past < DAY) {
        return format.format(-Math.floor(past / HOUR), "hour");
    }

    return format.format(-Math.floor(past / DAY), "day");
}
