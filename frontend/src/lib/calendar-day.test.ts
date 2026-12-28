import { expect, test } from "vitest";
import {
    addDays,
    inSentence,
    momentIn,
    nameOfDay,
    nameOfMoment,
    nextMonday,
} from "./calendar-day";

const TODAY = "2026-12-30";

test("knows the day and the time in another time zone", () => {
    const moment = "2026-12-31T20:00:00Z";

    expect(momentIn("Asia/Kolkata", moment)).toEqual({
        date: "2027-01-01",
        time: "01:30",
    });
    expect(momentIn("America/New_York", moment)).toEqual({
        date: "2026-12-31",
        time: "15:00",
    });
});

test("counts days over the end of a month and a year", () => {
    expect(addDays("2026-12-31", 1)).toBe("2027-01-01");
    expect(addDays("2028-02-28", 1)).toBe("2028-02-29");
});

test.each([
    ["2027-01-03", "2027-01-04"], // Sunday
    ["2027-01-04", "2027-01-11"], // Monday
    ["2027-01-05", "2027-01-11"], // Tuesday
])("next week after %s starts on %s", (day, monday) => {
    expect(nextMonday(day)).toBe(monday);
});

test.each([
    ["2026-12-29", "Yesterday"],
    ["2026-12-30", "Today"],
    ["2026-12-31", "Tomorrow"],
    ["2027-01-05", "Tuesday"],
    ["2027-01-06", "6 January 2027"],
    ["2026-12-20", "Sun 20 December"],
])("the name of %s is %s", (day, name) => {
    expect(nameOfDay(day, TODAY)).toBe(name);
});

test("writes a time only when there is one", () => {
    expect(nameOfMoment({ date: TODAY, time: "18:30" }, TODAY)).toBe(
        "Today at 18:30",
    );
    expect(nameOfMoment({ date: TODAY, time: null }, TODAY)).toBe("Today");
});

test("only some names change inside a sentence", () => {
    expect(inSentence("Tomorrow at 18:30")).toBe("tomorrow at 18:30");
    expect(inSentence("Friday at 18:30")).toBe("Friday at 18:30");
});
