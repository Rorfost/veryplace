type Rgb = [red: number, green: number, blue: number];

export const colorFormats = ["HEX", "RGB", "OKLCH"] as const;

export type ColorFormat = (typeof colorFormats)[number];

/** Reads "#30d", "3048dc", "rgb(48, 72, 220)" and what the browser answers for a color. */
export function readColor(text: string): Rgb | null {
    const hex = /^#?([\da-f]{3}|[\da-f]{6})$/i.exec(text.trim())?.[1];

    if (hex) {
        const long = hex.length === 3 ? hex.replace(/./g, "$&$&") : hex;

        return [0, 2, 4].map((at) =>
            parseInt(long.slice(at, at + 2), 16),
        ) as Rgb;
    }

    const parts = /^rgba?\(\s*(\d+)[\s,]+(\d+)[\s,]+(\d+)/i.exec(text.trim());
    const color = parts?.slice(1).map(Number);

    return color?.every((part) => part <= 255) ? (color as Rgb) : null;
}

/** The light of one part of a color, from 0 to 1. Our eyes do not see the numbers of RGB evenly. */
const toLight = (part: number) =>
    part / 255 <= 0.04045
        ? part / 255 / 12.92
        : ((part / 255 + 0.055) / 1.055) ** 2.4;

export function writeColor(color: Rgb, format: ColorFormat): string {
    if (format === "HEX") {
        return `#${color.map((part) => part.toString(16).padStart(2, "0")).join("")}`;
    }

    return format === "RGB" ? `rgb(${color.join(" ")})` : toOklch(color);
}

/** The numbers come from the definition of OKLab. */
function toOklch(color: Rgb) {
    const [red, green, blue] = color.map(toLight);
    const long = Math.cbrt(
        0.4122214708 * red + 0.5363325363 * green + 0.0514459929 * blue,
    );
    const middle = Math.cbrt(
        0.2119034982 * red + 0.6806995451 * green + 0.1073969566 * blue,
    );
    const short = Math.cbrt(
        0.0883024619 * red + 0.2817188376 * green + 0.6299787005 * blue,
    );
    const lightness =
        0.2104542553 * long + 0.793617785 * middle - 0.0040720468 * short;
    const a = 1.9779984951 * long - 2.428592205 * middle + 0.4505937099 * short;
    const b = 0.0259040371 * long + 0.7827717662 * middle - 0.808675766 * short;
    const chroma = Math.hypot(a, b);
    // A gray has no hue, only a rounding error.
    const hue =
        chroma < 0.0005 ? 0 : ((Math.atan2(b, a) * 180) / Math.PI + 360) % 360;

    return `oklch(${+(lightness * 100).toFixed(1)}% ${+chroma.toFixed(3)} ${+hue.toFixed(1)})`;
}

/** How well a text is readable on a background, from 1 to 21. The formula comes from WCAG. */
export function contrastOf(one: Rgb, other: Rgb) {
    const [bright, dark] = [one, other]
        .map((color) => {
            const [red, green, blue] = color.map(toLight);

            return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
        })
        .sort((a, b) => b - a);

    return (bright + 0.05) / (dark + 0.05);
}
