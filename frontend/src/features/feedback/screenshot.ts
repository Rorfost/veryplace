import { shrinkPicture } from "@/lib/picture";

/** As much as a screen with 2560 x 1560 pixels. Our backend accepts a little more. */
const MAX_PIXELS = 4_000_000;

/** A picture of a long page can be this high. */
const MAX_SIDE = 8000;

/** Every word must stay readable, also in a long picture. So the number of pixels is the limit. */
export function scaleFor({ width, height }: { width: number; height: number }) {
    return Math.min(
        1,
        MAX_SIDE / Math.max(width, height),
        Math.sqrt(MAX_PIXELS / (width * height)),
    );
}

/** Makes a picture small enough for our backend. */
export async function prepareScreenshot(file: File) {
    const picture = await shrinkPicture(file, scaleFor);

    return new File([picture], "screenshot.jpg", { type: picture.type });
}
