import { afterEach, expect, test } from "vitest";
import {
    findIncoming,
    forgetIncoming,
    keepIncoming,
    readIncoming,
} from "./incoming-thing";

const NOW = 1_000_000_000;

const read = (sent: Record<string, string>) =>
    readIncoming(`#${new URLSearchParams(sent)}`, NOW);

afterEach(forgetIncoming);

test("reads what the button in the browser sends", () => {
    expect(
        read({
            address: "https://food.example/goa?a=1#menu",
            title: "Best fish & rice",
            text: "Open until 22:00",
        }),
    ).toEqual({
        address: "https://food.example/goa?a=1#menu",
        title: "Best fish & rice",
        text: "Open until 22:00",
        cameAt: NOW,
    });
});

test("finds the address in the text, because Android puts it there", () => {
    expect(read({ text: "Best fish in Goa https://food.example/goa" })).toEqual(
        {
            address: "https://food.example/goa",
            title: "Best fish in Goa",
            text: "Best fish in Goa",
            cameAt: NOW,
        },
    );
    expect(read({ title: "Fish", text: "https://food.example/" })).toEqual({
        address: "https://food.example/",
        title: "Fish",
        text: undefined,
        cameAt: NOW,
    });
});

test("words without an address stay words", () => {
    expect(read({ title: "Packing", text: "Sun cream" }).address).toBe(
        undefined,
    );
    expect(read({ title: "Packing", text: "Sun cream" }).text).toBe(
        "Packing\nSun cream",
    );
});

test("waits for a login, but not for the next person", () => {
    keepIncoming(read({ text: "Sun cream" }));

    expect(findIncoming(NOW + 60_000)?.text).toBe("Sun cream");
    expect(findIncoming(NOW + 60 * 60_000)).toBe(undefined);
});
