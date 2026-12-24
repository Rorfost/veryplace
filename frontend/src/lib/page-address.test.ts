import { expect, test } from "vitest";
import { isInsidePage } from "./page-address";

test.each([
    ["/notes", true],
    ["/notes/1", true],
    ["/notes-old", false],
    ["/", false],
    ["/shared/notes", false],
])("%s is inside /notes: %s", (address, expected) => {
    expect(isInsidePage(address, "/notes")).toBe(expected);
});
