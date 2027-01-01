import { expect, test } from "vitest";
import { contrastOf, readColor, writeColor } from "./color";

test("reads and writes a color in every format", () => {
    const blue = readColor("#3048dc")!;

    expect(blue).toEqual([48, 72, 220]);
    expect(readColor("rgb(48, 72, 220)")).toEqual(blue);
    expect(readColor("fff")).toEqual([255, 255, 255]);
    expect(writeColor(blue, "HEX")).toBe("#3048dc");
    expect(writeColor(blue, "RGB")).toBe("rgb(48 72 220)");
    expect(writeColor(blue, "OKLCH")).toBe("oklch(48.8% 0.225 268.6)");
    expect(writeColor([255, 255, 255], "OKLCH")).toBe("oklch(100% 0 0)");
});

test("knows what is not a color", () => {
    for (const text of ["", "blue", "#12", "rgb(300, 0, 0)"]) {
        expect(readColor(text)).toBeNull();
    }
});

test("measures the contrast", () => {
    expect(contrastOf([0, 0, 0], [255, 255, 255])).toBe(21);
    expect(contrastOf([48, 72, 220], [48, 72, 220])).toBe(1);
});
