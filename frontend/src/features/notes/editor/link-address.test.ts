import { expect, test } from "vitest";
import { isSafeAddress, toLinkAddress } from "./link-address";

test.each([
    ["https://example.com/a?b=c#d", "https://example.com/a?b=c#d"],
    ["  http://example.com ", "http://example.com"],
    ["example.com", "https://example.com"],
    ["example.com/trip to", undefined],
    ["example.com:8080/trip", "https://example.com:8080/trip"],
    ["asha@example.com", "mailto:asha@example.com"],
    ["mailto:asha@example.com", "mailto:asha@example.com"],
    ["tel:+911234567", "tel:+911234567"],
    ["trip", undefined],
    ["", undefined],
    ["/settings", undefined],
    ["javascript:alert(1)", undefined],
    ["javascript:alert.x", undefined],
    ["data:text/html,a.b", undefined],
    ["ftp://example.com", undefined],
])("%s becomes %s", (typed, address) => {
    expect(toLinkAddress(typed)).toBe(address);
});

test.each([
    "javascript:alert(1)",
    " https://example.com",
    "java\nscript:alert(1)",
    "//example.com",
    "https://",
    "https://exa mple.com",
])("%j is not safe", (address) => {
    expect(isSafeAddress(address)).toBe(false);
});
