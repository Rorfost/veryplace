package com.veryplace.common;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Opens a picture of a user, and draws it again as a JPEG. Never keep the file of the user: a new picture has only what
 * everybody can see, and not the place where a photo was taken.
 */
public final class Pictures {

    private static final List<String> FORMATS = List.of("jpeg", "png");
    private static final float QUALITY = 0.85f;

    private Pictures() {}

    /**
     * Opens a JPEG or a PNG.
     *
     * @param maxSide how wide and how high it can be, in pixels
     * @param maxPixels all pixels together. A small file can hold a picture that would fill our memory
     * @return empty when we cannot read it, or when it is too large
     */
    public static Optional<BufferedImage> open(InputStream content, int maxSide, int maxPixels) {
        return read(content, maxSide, maxPixels, reader -> reader.read(0));
    }

    private static Optional<BufferedImage> read(
            InputStream content, int maxSide, int maxPixels, PictureStep readPicture) {

        try (ImageInputStream input = new MemoryCacheImageInputStream(content)) {
            ImageReader reader = readerFor(input);

            try {
                reader.setInput(input, true, true);

                // Reads only the first bytes, so check it before the whole picture goes into our memory.
                long width = reader.getWidth(0);
                long height = reader.getHeight(0);
                boolean isTooLarge = Math.max(width, height) > maxSide || width * height > maxPixels;

                return isTooLarge ? Optional.empty() : Optional.of(readPicture.apply(reader));
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException exception) {
            // For a broken picture, Java throws many different errors.
            return Optional.empty();
        }
    }

    /**
     * Opens a JPEG or a PNG much smaller than it is. A large photo would need too much memory otherwise.
     *
     * @param width about how wide it must be at least, and the same for the height. The result can be up to four times larger
     * @param maxPixels all pixels of the original together
     * @return empty when we cannot read it, or when it is too large
     */
    public static Optional<BufferedImage> openSmaller(
            InputStream content, int width, int height, int maxSide, int maxPixels) {

        return read(content, maxSide, maxPixels, reader -> {
            double tooLarge = Math.max((double) reader.getWidth(0) / width, (double) reader.getHeight(0) / height);
            // Leaves enough pixels to draw it nicely in its last size.
            int step = Math.max(1, (int) (tooLarge / 2));

            ImageReadParam settings = reader.getDefaultReadParam();
            settings.setSourceSubsampling(step, step, 0, 0);

            return reader.read(0, settings);
        });
    }

    /** Draws the whole picture in this size. */
    public static byte[] drawJpeg(BufferedImage picture, int width, int height) {
        boolean hasThisSize = picture.getWidth() == width && picture.getHeight() == height;
        Image inThisSize = hasThisSize ? picture : picture.getScaledInstance(width, height, Image.SCALE_AREA_AVERAGING);

        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = copy.createGraphics();

        // A JPEG cannot be transparent.
        canvas.drawImage(inThisSize, 0, 0, Color.WHITE, null);
        canvas.dispose();

        return toJpeg(copy);
    }

    @FunctionalInterface
    private interface PictureStep {

        BufferedImage apply(ImageReader reader) throws IOException;
    }

    /** Looks at the content. The name of the file can say anything. */
    private static ImageReader readerFor(ImageInputStream input) throws IOException {
        for (String format : FORMATS) {
            ImageReader reader = ImageIO.getImageReadersByFormatName(format).next();

            if (reader.getOriginatingProvider().canDecodeInput(input)) {
                return reader;
            }
        }

        throw new IOException("Not a JPEG or a PNG");
    }

    private static byte[] toJpeg(BufferedImage picture) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(QUALITY);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(picture, null, null), settings);
        } catch (IOException exception) {
            // It writes only into our memory.
            throw new UncheckedIOException(exception);
        } finally {
            writer.dispose();
        }

        return bytes.toByteArray();
    }
}
