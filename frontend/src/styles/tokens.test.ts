import { readFileSync } from "node:fs";
import { expect, test } from "vitest";

const copy = readFileSync("src/styles/tokens.css", "utf8");
const original = readFileSync("../branding/tokens.css", "utf8");

type Colors = Record<string, string>;

/** Reads the colors of every block that has this selector. */
function readBlocks(selector: string): Colors {
    const css = copy.replace(/\/\*[\s\S]*?\*\//g, "");
    const colors: Colors = {};

    for (const [, selectors, body] of css.matchAll(/([^{}]+)\{([^}]*)\}/g)) {
        if (!selectors.split(",").some((name) => name.trim() === selector)) {
            continue;
        }

        for (const [, name, value] of body.matchAll(
            /--vp-([\w-]+):([^;]+);/g,
        )) {
            colors[name] = value.trim();
        }
    }

    return colors;
}

function toHex(colors: Colors, name: string): string {
    const value = colors[name];

    if (value === undefined) {
        throw new Error(`There is no color with the name "${name}".`);
    }

    const other = value.match(/^var\(--vp-([\w-]+)\)$/);

    return other ? toHex(colors, other[1]) : value;
}

/** How bright a color looks, from 0 to 1. The formula comes from WCAG. */
function brightness(hex: string): number {
    const [red, green, blue] = [1, 3, 5].map((start) => {
        const part = parseInt(hex.slice(start, start + 2), 16) / 255;

        return part <= 0.04045 ? part / 12.92 : ((part + 0.055) / 1.055) ** 2.4;
    });

    return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

function contrast(colors: Colors, one: string, two: string): number {
    const [light, dark] = [one, two]
        .map((name) => brightness(toHex(colors, name)))
        .sort((a, b) => b - a);

    return (light + 0.05) / (dark + 0.05);
}

const light = readBlocks(":root");
const dark = { ...light, ...readBlocks(".dark") };
const onLightArea = readBlocks('[data-field="brand"]');
const onDarkArea = readBlocks('.dark [data-field="brand"]:not(.dark .light *)');

/** The large areas of the brand have their own colors, in each theme. */
const themes = {
    light,
    dark,
    "light, on a large area": { ...light, ...onLightArea },
    "dark, on a large area": {
        ...dark,
        ...onLightArea,
        ...onDarkArea,
    },
};

const backgrounds = ["bg", "surface", "surface-muted", "overlay"];
const messages = ["error", "success", "warning", "info"];

const textPairs = [
    ...["text", "text-muted", "link", ...messages].flatMap((text) =>
        backgrounds.map((background) => [text, background]),
    ),
    ...messages.flatMap((message) => [
        [message, `${message}-soft`],
        ["text", `${message}-soft`],
        ["text-muted", `${message}-soft`],
        ["link", `${message}-soft`],
    ]),
    ["text", "surface-muted-hover"],
    ["on-primary", "primary"],
    ["on-primary", "primary-hover"],
    ["on-danger", "danger"],
    ["on-danger", "danger-hover"],
    ["on-soft", "soft"],
    ["on-mark", "mark"],
    ["on-leaf-1", "leaf-1"],
    ["on-leaf-2", "leaf-2"],
    ["on-leaf-3", "leaf-3"],
    ["on-leaf-4", "leaf-4"],
];

const shapePairs = [
    "field",
    "field-hover",
    "focus",
    "primary",
    "danger",
    "leaf-4",
].flatMap((shape) =>
    ["bg", "surface", "overlay"].map((background) => [shape, background]),
);

// A wrong name of a block finds no colors, and then the checks below would look at the wrong ones.
test("finds the colors of every block", () => {
    expect(Object.keys(dark).length).toBeGreaterThan(
        Object.keys(onLightArea).length,
    );
    expect(onDarkArea).not.toEqual({});
    expect(onLightArea).not.toEqual({});
});

test("the frontend uses the same tokens as the brand folder", () => {
    expect(copy).toBe(original);
});

/** The pairs that have too little contrast, so an error names all of them. */
function findWeakPairs(colors: Colors, pairs: string[][], needed: number) {
    return pairs.filter(([one, two]) => contrast(colors, one, two) < needed);
}

test.each(Object.entries(themes))(
    "%s: all text is easy to read",
    (_, colors) => {
        expect(findWeakPairs(colors, textPairs, 4.5)).toEqual([]);
    },
);

test.each(Object.entries(themes))(
    "%s: all shapes are easy to see",
    (_, colors) => {
        expect(findWeakPairs(colors, shapePairs, 3)).toEqual([]);
    },
);
