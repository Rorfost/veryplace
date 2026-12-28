import { expect, test } from "vitest";
import { timeAgo } from "./time-ago";

const now = Date.parse("2026-12-25T12:00:00Z");

test.each([
    ["2026-12-25T12:00:00Z", "just now"],
    ["2026-12-25T11:59:01Z", "just now"],
    ["2026-12-25T11:59:00Z", "1 minute ago"],
    ["2026-12-25T11:01:00Z", "59 minutes ago"],
    ["2026-12-25T11:00:00Z", "1 hour ago"],
    ["2026-12-24T12:01:00Z", "23 hours ago"],
    ["2026-12-24T12:00:00Z", "1 day ago"],
    ["2026-11-26T12:00:00Z", "29 days ago"],
])("%s was %s", (date, words) => {
    expect(timeAgo(date, now)).toBe(words);
});

test("a clock that is a little slow does not show the future", () => {
    expect(timeAgo("2026-12-25T12:03:00Z", now)).toBe("just now");
});
