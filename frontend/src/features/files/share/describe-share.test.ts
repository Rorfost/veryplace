import { expect, test } from "vitest";
import { someShare } from "@/test/some-file";
import { describeShare } from "./describe-share";

test.each([
    [null, "Only you can see it"],
    [{}, "Shared, 0 downloads"],
    [{ openCount: 1 }, "Shared, 1 download"],
    [{ openCount: 3, maxOpens: 10 }, "Shared, 3 of 10 downloads"],
    [{ status: "TURNED_OFF" as const }, "Link turned off"],
    [{ status: "EXPIRED" as const }, "Link expired"],
    [{ status: "USED_UP" as const }, "Link used up"],
    [{ status: "BLOCKED" as const }, "Link blocked by VeryPlace"],
])("%o is '%s'", (changes, text) => {
    expect(describeShare(changes && { ...someShare, ...changes })).toBe(text);
});
