import { expect, test } from "vitest";
import { withoutScheme } from "./short-address";

test.each([
    ["https://example.com/", "example.com"],
    ["http://example.com/a/?b=1", "example.com/a/?b=1"],
    ["https://example.com/a/", "example.com/a"],
    [
        "https://example.com/?to=https://b.example",
        "example.com/?to=https://b.example",
    ],
])("%s is shown as %s", (url, shown) => {
    expect(withoutScheme(url)).toBe(shown);
});
