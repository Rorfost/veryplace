import {
    type Area,
    drawPicture,
    openPicture,
    shrinkPicture,
} from "@/lib/picture";

/** Enough for a sharp photo with zoom, and small enough to move smoothly on a phone. */
const MAX_SIDE = 2048;

/** Our backend makes it smaller again. Until then, the user waits for less. */
const MAX_PHOTO_SIDE = 1024;

/** Makes a picture ready for the crop area and returns its address. */
export async function preparePicture(file: Blob) {
    const smaller = await shrinkPicture(
        file,
        ({ width, height }) => MAX_SIDE / Math.max(width, height),
    );

    return URL.createObjectURL(smaller);
}

/** Cuts the square out that the user has chosen. */
export async function cutOut(address: string, area: Area) {
    const side = Math.min(area.width, MAX_PHOTO_SIDE);
    const photo = await drawPicture(await openPicture(address), area, {
        width: side,
        height: side,
    });

    return new File([photo], "photo.jpg", { type: photo.type });
}
