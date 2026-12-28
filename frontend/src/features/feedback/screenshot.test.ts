import { expect, test } from "vitest";
import { scaleFor } from "./screenshot";

test.each([
    ["a phone", 1179, 2556],
    ["a laptop", 1920, 1080],
])("the picture of %s keeps its size", (_, width, height) => {
    expect(scaleFor({ width, height })).toBe(1);
});

/** The backend refuses more than 4,194,304 pixels, and more than 8192 on one side. */
test.each([
    ["a large screen", 3840, 2160],
    ["a long page on a phone", 1080, 9000],
    ["a very long page", 400, 30_000],
    ["a photo", 4032, 3024],
])(
    "the picture of %s gets small enough for the backend",
    (_, width, height) => {
        const scale = scaleFor({ width, height });
        const newWidth = Math.round(width * scale);
        const newHeight = Math.round(height * scale);

        expect(scale).toBeLessThan(1);
        expect(newWidth * newHeight).toBeLessThanOrEqual(4_194_304);
        expect(Math.max(newWidth, newHeight)).toBeLessThanOrEqual(8192);
    },
);

test("a long page stays readable", () => {
    const scale = scaleFor({ width: 1080, height: 9000 });

    expect(Math.round(1080 * scale)).toBeGreaterThan(600);
});
