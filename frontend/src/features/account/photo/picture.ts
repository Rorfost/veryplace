/** Enough for a sharp photo with zoom, and small enough to move smoothly on a phone. */
const MAX_SIDE = 2048;

/** Our backend makes it smaller again. Until then, the user waits for less. */
const MAX_PHOTO_SIDE = 1024;

const MAX_BYTES = 20 * 1024 * 1024;

/** The part of a picture that the user wants, in pixels. */
export type Area = { x: number; y: number; width: number; height: number };

/** Its message is written for the user. */
export class PictureError extends Error {}

/**
 * Makes a picture ready for the crop area and returns its address. Every kind of picture that this
 * browser can open works, also one that our backend does not know.
 */
export async function preparePicture(file: Blob) {
    if (file.size > MAX_BYTES) {
        throw new PictureError(
            "This picture is larger than 20 MB. Choose a smaller one.",
        );
    }

    const address = URL.createObjectURL(file);

    try {
        const image = await open(address);
        const { naturalWidth: width, naturalHeight: height } = image;
        const scale = Math.min(1, MAX_SIDE / Math.max(width, height));

        const smaller = await draw(
            image,
            { x: 0, y: 0, width, height },
            { width: width * scale, height: height * scale },
        );

        return URL.createObjectURL(smaller);
    } finally {
        URL.revokeObjectURL(address);
    }
}

/** Cuts the square out that the user has chosen. */
export async function cutOut(address: string, area: Area) {
    const side = Math.min(area.width, MAX_PHOTO_SIDE);
    const photo = await draw(await open(address), area, {
        width: side,
        height: side,
    });

    return new File([photo], "photo.jpg", { type: photo.type });
}

/** The browser also turns a photo that was taken with the phone on its side. */
async function open(address: string) {
    const image = new Image();
    image.src = address;

    try {
        await image.decode();
    } catch {
        throw cannotOpen();
    }

    // Some drawings do not say how large they are.
    if (image.naturalWidth === 0 || image.naturalHeight === 0) {
        throw cannotOpen();
    }

    return image;
}

/** Draws a part of the picture in a new size. Nothing else from the file is left, such as the place. */
async function draw(
    image: HTMLImageElement,
    from: Area,
    size: { width: number; height: number },
) {
    const canvas = document.createElement("canvas");
    canvas.width = Math.max(1, Math.round(size.width));
    canvas.height = Math.max(1, Math.round(size.height));

    const context = canvas.getContext("2d");

    if (!context) {
        throw cannotOpen();
    }

    // A JPEG cannot be transparent. Without this, those parts would be black.
    context.fillStyle = "white";
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.imageSmoothingQuality = "high";
    context.drawImage(
        image,
        from.x,
        from.y,
        from.width,
        from.height,
        0,
        0,
        canvas.width,
        canvas.height,
    );

    const result = await new Promise<Blob | null>((resolve) =>
        canvas.toBlob(resolve, "image/jpeg", 0.92),
    );

    if (!result) {
        throw cannotOpen();
    }

    return result;
}

function cannotOpen() {
    return new PictureError(
        "This browser cannot open the picture. Choose a JPEG or PNG picture.",
    );
}
