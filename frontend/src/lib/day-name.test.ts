import { expect, test } from "vitest";
import { toDayName } from "./day-name";

/** In the time zone of this computer, like the page of a user. */
const at = (...time: [number, number, number, number, number]) =>
    new Date(...time).toISOString();

const now = new Date(2027, 0, 1, 0, 30).getTime();

test.each([
    [at(2027, 0, 1, 0, 0), "Today"],
    [at(2026, 11, 31, 23, 59), "Yesterday"],
    [at(2026, 11, 31, 0, 0), "Yesterday"],
    [at(2026, 11, 30, 23, 59), "30 December 2026"],
])("%s was %s", (date, name) => {
    expect(toDayName(date, now)).toBe(name);
});

test("a day of this year has no year", () => {
    const march = new Date(2027, 2, 9, 8, 0).getTime();

    expect(toDayName(at(2027, 0, 1, 12, 0), march)).toBe("1 January");
});
