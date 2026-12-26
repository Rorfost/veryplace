import type { Analytics } from "./queries";

/** One bar of the chart. It is one day, or one week when there are many days. */
export type Bar = { from: string; to: string; opens: number };

/** With more bars, each one is too thin to see and to point at. */
const MOST_BARS = 90;

const DAYS_IN_A_WEEK = 7;

export function toBars(days: Analytics["days"]): Bar[] {
    const daysInABar = days.length > MOST_BARS ? DAYS_IN_A_WEEK : 1;
    const bars: Bar[] = [];

    for (let start = 0; start < days.length; start += daysInABar) {
        const part = days.slice(start, start + daysInABar);

        bars.push({
            from: part[0].date,
            to: part[part.length - 1].date,
            opens: part.reduce((sum, { opens }) => sum + opens, 0),
        });
    }

    return bars;
}

// The backend sends only the day. Without UTC, it is the day before in America.
const dayFormat = new Intl.DateTimeFormat("en-GB", {
    weekday: "long",
    day: "numeric",
    month: "long",
    timeZone: "UTC",
});

const shortFormat = new Intl.DateTimeFormat("en-GB", {
    day: "numeric",
    month: "short",
    timeZone: "UTC",
});

export const toShortDay = (date: string) => shortFormat.format(new Date(date));

/** Such as "Wednesday 23 December", or "17–23 Dec" for a week. */
export function toBarName({ from, to }: Bar) {
    return from === to
        ? dayFormat.format(new Date(from)).replace(",", "")
        : shortFormat.formatRange(new Date(from), new Date(to));
}

/** The number at the top line of the chart. Its half is on the middle line, so it is always even. */
export function toChartTop(highest: number) {
    const power = 10 ** Math.floor(Math.log10(Math.max(highest, 1)));

    for (const step of [1, 2, 3, 4, 5, 6, 8]) {
        const top = step * power;

        if (top >= highest && top % 2 === 0) {
            return top;
        }
    }

    return 10 * power;
}
