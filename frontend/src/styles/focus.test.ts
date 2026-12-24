import { globSync, readFileSync } from "node:fs";
import { expect, test } from "vitest";

/**
 * In Tailwind, "outline-none" also switches off "focus-visible:outline-2" on the same element.
 * Users of a keyboard then cannot see where they are. "outline-none" is only for elements that
 * show the focus in another way, such as the border of an input.
 */
test("no element switches off its own focus outline", () => {
    const wrong = globSync("src/**/*.{ts,tsx}").filter((file) =>
        /\boutline-none\b[^"]*focus-visible:outline-\d|focus-visible:outline-\d[^"]*\boutline-none\b/.test(
            file.includes(".test.") ? "" : readFileSync(file, "utf8"),
        ),
    );

    expect(wrong).toEqual([]);
});
