import { expect, test } from "vitest";
import { daysLeft } from "./days-left";

const now = Date.parse("2027-01-10T12:00:00Z");

test.each([
    ["2027-02-09T12:00:00Z", "30 days left", false],
    ["2027-01-13T12:00:01Z", "4 days left", false],
    ["2027-01-13T12:00:00Z", "3 days left", true],
    ["2027-01-11T12:00:01Z", "2 days left", true],
    ["2027-01-11T12:00:00Z", "Last day", true],
    // The page was open for a while.
    ["2027-01-10T11:00:00Z", "Last day", true],
])("until %s: %s", (restoreUntil, text, isSoon) => {
    expect(daysLeft(restoreUntil, now)).toEqual({ text, isSoon });
});
