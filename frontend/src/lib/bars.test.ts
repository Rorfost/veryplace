import { expect, test } from "vitest";
import {
    type DayValue,
    toBarName,
    toBars,
    toChartTop,
    toSizeTop,
} from "./bars";

const days = (count: number): DayValue[] =>
    Array.from({ length: count }, (_, index) => ({
        date: new Date(Date.UTC(2026, 0, index + 1)).toISOString().slice(0, 10),
        value: index,
    }));

test("each day has its bar", () => {
    const bars = toBars(days(90));

    expect(bars).toHaveLength(90);
    expect(bars[2]).toEqual({
        from: "2026-01-03",
        to: "2026-01-03",
        value: 2,
    });
});

test("many days become whole weeks", () => {
    const bars = toBars(days(364));

    expect(bars).toHaveLength(52);
    expect(bars[0]).toEqual({
        from: "2026-01-01",
        to: "2026-01-07",
        value: 0 + 1 + 2 + 3 + 4 + 5 + 6,
    });
    expect(bars[51].to).toBe("2026-12-30");
});

test("the size of a week is the one at its end", () => {
    expect(toBars(days(364), "last")[0].value).toBe(6);
});

test("leaves out the days that nobody knows", () => {
    const week = days(364);
    week[6].value = null;

    expect(toBars(week)[0].value).toBe(0 + 1 + 2 + 3 + 4 + 5);
    expect(toBars(week, "last")[0].value).toBe(5);

    const unknown = week.map(({ date }) => ({ date, value: null }));
    expect(toBars(unknown)[0].value).toBeNull();
});

test("names a day and a week", () => {
    expect(toBarName({ from: "2026-12-23", to: "2026-12-23" })).toBe(
        "Wednesday 23 December",
    );
    expect(toBarName({ from: "2026-12-17", to: "2026-12-23" })).toMatch(
        /^17\s?–\s?23 Dec$/,
    );
});

test.each([
    [0, 2],
    [1, 2],
    [2, 2],
    [3, 4],
    [7, 8],
    [9, 10],
    [10, 10],
    [11, 20],
    [21, 30],
    [45, 50],
    [85, 100],
    [1200, 2000],
])("the top line for %i opens is %i", (highest, top) => {
    expect(toChartTop(highest)).toBe(top);
});

const KB = 1024;
const MB = KB * KB;

test.each([
    [0, 2 * KB],
    [300 * KB, 300 * KB],
    [1.3 * MB, 2 * MB],
    [45 * MB, 50 * MB],
    [900 * MB, 1000 * MB],
    [3 * KB * MB, 4 * KB * MB],
])("the top line for %i bytes is at %i", (bytes, top) => {
    expect(toSizeTop(bytes)).toBe(top);
});
