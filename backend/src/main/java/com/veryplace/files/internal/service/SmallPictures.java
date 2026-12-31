package com.veryplace.files.internal.service;

import com.veryplace.common.Pictures;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import org.springframework.core.io.Resource;

/** Draws a small JPEG of a large picture, and turns it when somebody held the phone the other way. */
final class SmallPictures {

    /** Sharp in the gallery of a phone and of a computer, and still small. */
    static final int MAX_WIDTH = 720;

    static final int MAX_HEIGHT = 1440;

    private static final int MAX_SIDE = 20_000;

    /** The largest cameras of phones. */
    private static final int MAX_PIXELS = 52_000_000;

    /** Java keeps all layers of such a picture in the memory. */
    private static final int MAX_PROGRESSIVE_PIXELS = 16_000_000;

    private SmallPictures() {}

    /**
     * @param original is read two times
     * @return empty when we cannot read it, or when it is too large
     */
    static Optional<byte[]> draw(Resource original) throws IOException {
        JpegFacts facts = JpegFacts.read(original.getInputStream());
        int maxPixels = facts.isProgressive() ? MAX_PROGRESSIVE_PIXELS : MAX_PIXELS;

        try (InputStream content = original.getInputStream()) {
            return Pictures.openSmaller(content, MAX_WIDTH, MAX_HEIGHT, MAX_SIDE, maxPixels)
                    .map(picture -> turn(picture, facts.orientation()))
                    .map(SmallPictures::drawInItsSize);
        }
    }

    private static byte[] drawInItsSize(BufferedImage picture) {
        double scale = Math.min(
                1, Math.min((double) MAX_WIDTH / picture.getWidth(), (double) MAX_HEIGHT / picture.getHeight()));

        return Pictures.drawJpeg(picture, scaled(picture.getWidth(), scale), scaled(picture.getHeight(), scale));
    }

    private static int scaled(int length, double scale) {
        return Math.max(1, (int) Math.round(length * scale));
    }

    private static BufferedImage turn(BufferedImage picture, int orientation) {
        if (orientation == 1) {
            return picture;
        }

        int width = picture.getWidth();
        int height = picture.getHeight();
        int right = width - 1;
        int bottom = height - 1;

        BufferedImage turned = orientation >= 5
                ? new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB)
                : new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = picture.getRGB(x, y);

                switch (orientation) {
                    case 2 -> turned.setRGB(right - x, y, color);
                    case 3 -> turned.setRGB(right - x, bottom - y, color);
                    case 4 -> turned.setRGB(x, bottom - y, color);
                    case 5 -> turned.setRGB(y, x, color);
                    case 6 -> turned.setRGB(bottom - y, x, color);
                    case 7 -> turned.setRGB(bottom - y, right - x, color);
                    default -> turned.setRGB(y, right - x, color);
                }
            }
        }

        return turned;
    }
}
