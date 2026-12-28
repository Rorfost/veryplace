package com.veryplace.account.internal.photo;

import com.veryplace.common.Pictures;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/** Makes a small square JPEG from a picture of a user. */
final class SquarePicture {

    /** In pixels. Large enough for a sharp photo on every screen. */
    private static final int MAX_SIDE = 512;

    /** Our website sends at most 1024 x 1024 pixels. */
    private static final int MAX_SIDE_OF_THE_ORIGINAL = 2048;

    private SquarePicture() {}

    /**
     * Takes the middle, and never makes a small picture larger.
     *
     * @throws InvalidPhotoException when this is not a JPEG or a PNG, or when it is too large
     */
    static byte[] from(InputStream content) {
        BufferedImage picture = Pictures.open(
                        content, MAX_SIDE_OF_THE_ORIGINAL, MAX_SIDE_OF_THE_ORIGINAL * MAX_SIDE_OF_THE_ORIGINAL)
                .orElseThrow(InvalidPhotoException::new);

        int side = Math.min(picture.getWidth(), picture.getHeight());
        int newSide = Math.min(side, MAX_SIDE);
        BufferedImage middle =
                picture.getSubimage((picture.getWidth() - side) / 2, (picture.getHeight() - side) / 2, side, side);

        return Pictures.drawJpeg(middle, newSide, newSide);
    }
}
