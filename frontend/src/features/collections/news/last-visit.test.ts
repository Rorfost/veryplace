import { beforeEach, expect, test } from "vitest";
import { findSeenBefore, rememberVisit } from "./last-visit";

const MINUTE = 60_000;

beforeEach(() => localStorage.clear());

test("at the first visit nothing is new, and later only what came after it", () => {
    expect(findSeenBefore("goa", 0)).toBeNull();
    rememberVisit("goa", 500, 0);

    // A reload is still the same visit.
    expect(findSeenBefore("goa", 5 * MINUTE)).toBeNull();
    rememberVisit("goa", 500, 5 * MINUTE);

    expect(findSeenBefore("goa", 60 * MINUTE)).toBe(500);
    expect(findSeenBefore("home", 60 * MINUTE)).toBeNull();
});

test("the marks stay for the whole visit, also when more things come", () => {
    rememberVisit("goa", 500, 0);
    rememberVisit("goa", 900, 60 * MINUTE);
    rememberVisit("goa", 950, 70 * MINUTE);

    expect(findSeenBefore("goa", 80 * MINUTE)).toBe(500);
    expect(findSeenBefore("goa", 200 * MINUTE)).toBe(950);
});

test("a broken memory is like a first visit", () => {
    localStorage.setItem("veryplace-visits", "[{}]");

    expect(findSeenBefore("goa", 0)).toBeNull();
    rememberVisit("goa", 500, 0);
    expect(findSeenBefore("goa", 60 * MINUTE)).toBe(500);
});
