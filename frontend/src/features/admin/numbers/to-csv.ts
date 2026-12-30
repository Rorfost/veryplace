import { chartGroups } from "./charts";
import type { DayNumbers } from "./queries";

const charts = chartGroups.flatMap((group) => group.charts);

/** One row for each day. A number that nobody knows is empty, because 0 would be wrong. */
export function toCsv(days: DayNumbers[]) {
    const names = charts.map(({ title, toShortText }) =>
        toShortText ? `${title} (bytes)` : title,
    );
    const rows = days.map((day) => [
        day.day,
        ...charts.map(({ number }) => day[number] ?? ""),
    ]);

    return [["Day", ...names], ...rows].map((row) => row.join(",")).join("\n");
}
