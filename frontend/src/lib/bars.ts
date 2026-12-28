/** One day in UTC, such as "2026-12-23". The value is null when nobody knows it. */
export type DayValue = { date: string; value: number | null };

/** One bar of a chart. It is one day, or one week when there are many days. */
export type Bar = { from: string; to: string; value: number | null };

/**
 * How seven days become one bar. "sum" is for something that happens, such as opens. "last" is for
 * the size of something, because the size of a week is the one at its end.
 */
export type WeekValue = "sum" | "last";

/** With more bars, each one is too thin to see and to point at. */
const MOST_BARS = 90;

const DAYS_IN_A_WEEK = 7;

export function toBars(days: DayValue[], weekValue: WeekValue = "sum"): Bar[] {
    const daysInABar = days.length > MOST_BARS ? DAYS_IN_A_WEEK : 1;
    const bars: Bar[] = [];

    for (let start = 0; start < days.length; start += daysInABar) {
        const part = days.slice(start, start + daysInABar);

        bars.push({
            from: part[0].date,
            to: part[part.length - 1].date,
            value: toOneValue(part, weekValue),
        });
    }

    return bars;
}

/** Leaves out the days that nobody knows. */
export function toOneValue(days: DayValue[], weekValue: WeekValue) {
    const known = days
        .map(({ value }) => value)
        .filter((value) => value !== null);

    if (known.length === 0) {
        return null;
    }

    return weekValue === "last"
        ? known[known.length - 1]
        : known.reduce((sum, value) => sum + value, 0);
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
export function toBarName({ from, to }: Pick<Bar, "from" | "to">) {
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

const KB = 1024;

/** The same for bytes. The lines are at whole numbers, such as "4 MB" and "2 MB". */
export function toSizeTop(bytes: number) {
    const unit = [KB ** 3, KB ** 2].find((size) => bytes > size) ?? KB;

    return toChartTop(bytes / unit) * unit;
}
