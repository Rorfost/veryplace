package com.veryplace.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Draws small pictures, so no test needs a real photo. */
public final class TestPictures {

    private TestPictures() {}

    /** @param format such as "png". A JPEG cannot be transparent */
    public static byte[] draw(String format, int width, int height, Color color) {
        int type = format.equals("png") ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage picture = new BufferedImage(width, height, type);
        fill(picture, 0, width, color);

        return write(picture, format);
    }

    /** Red on the left, blue in the middle and red on the right. The blue part is a square. */
    public static byte[] drawBlueMiddle(int width, int height) {
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        fill(picture, 0, width, Color.RED);
        fill(picture, (width - height) / 2, height, Color.BLUE);

        return write(picture, "png");
    }

    public static BufferedImage read(byte[] picture) {
        try {
            return ImageIO.read(new ByteArrayInputStream(picture));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** A JPEG changes every color a little. */
    public static void assertLooksLike(BufferedImage picture, int x, int y, Color expected) {
        Color color = new Color(picture.getRGB(x, y));

        assertThat(Math.abs(color.getRed() - expected.getRed())).isLessThan(12);
        assertThat(Math.abs(color.getGreen() - expected.getGreen())).isLessThan(12);
        assertThat(Math.abs(color.getBlue() - expected.getBlue())).isLessThan(12);
    }

    private static void fill(BufferedImage picture, int left, int width, Color color) {
        for (int x = left; x < left + width; x++) {
            for (int y = 0; y < picture.getHeight(); y++) {
                picture.setRGB(x, y, color.getRGB());
            }
        }
    }

    private static byte[] write(BufferedImage picture, String format) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(picture, format, bytes);

            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
