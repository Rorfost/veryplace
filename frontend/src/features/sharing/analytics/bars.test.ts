import { expect, test } from "vitest";
import { toBarName, toBars, toChartTop } from "./bars";

const days = (count: number) =>
    Array.from({ length: count }, (_, index) => ({
        date: new Date(Date.UTC(2026, 0, index + 1)).toISOString().slice(0, 10),
        opens: index,
    }));

test("each day has its bar", () => {
    const bars = toBars(days(90));

    expect(bars).toHaveLength(90);
    expect(bars[2]).toEqual({
        from: "2026-01-03",
        to: "2026-01-03",
        opens: 2,
    });
});

test("many days become whole weeks", () => {
    const bars = toBars(days(364));

    expect(bars).toHaveLength(52);
    expect(bars[0]).toEqual({
        from: "2026-01-01",
        to: "2026-01-07",
        opens: 0 + 1 + 2 + 3 + 4 + 5 + 6,
    });
    expect(bars[51].to).toBe("2026-12-30");
});

test("names a day and a week", () => {
    expect(toBarName({ from: "2026-12-23", to: "2026-12-23", opens: 0 })).toBe(
        "Wednesday 23 December",
    );
    expect(
        toBarName({ from: "2026-12-17", to: "2026-12-23", opens: 0 }),
    ).toMatch(/^17\s?–\s?23 Dec$/);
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
