package com.veryplace.account.internal.photo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Makes a small square JPEG from a picture of a user. It draws a new picture, so nothing else from the file stays, such
 * as the place where a photo was taken.
 */
final class SquarePicture {

    /** In pixels. Large enough for a sharp photo on every screen. */
    private static final int MAX_SIDE = 512;

    /** A small file can hold a picture that would fill our memory. Our website sends at most 1024 x 1024 pixels. */
    private static final int MAX_SIDE_OF_THE_ORIGINAL = 2048;

    private static final List<String> FORMATS = List.of("jpeg", "png");
    private static final float QUALITY = 0.85f;

    private SquarePicture() {}

    /** @throws InvalidPhotoException when this is not a JPEG or a PNG, or when it is too large */
    static byte[] from(InputStream content) {
        try (ImageInputStream input = new MemoryCacheImageInputStream(content)) {
            return write(cut(read(input)));
        } catch (IOException | RuntimeException exception) {
            // For a broken picture, Java throws many different errors.
            throw new InvalidPhotoException();
        }
    }

    private static BufferedImage read(ImageInputStream input) throws IOException {
        ImageReader reader = readerFor(input);

        try {
            reader.setInput(input, true, true);

            // Reads only the first bytes, so check it before the whole picture goes into our memory.
            if (Math.max(reader.getWidth(0), reader.getHeight(0)) > MAX_SIDE_OF_THE_ORIGINAL) {
                throw new InvalidPhotoException();
            }

            return reader.read(0);
        } finally {
            reader.dispose();
        }
    }

    /** Looks at the content. The name of the file can say anything. */
    private static ImageReader readerFor(ImageInputStream input) throws IOException {
        for (String format : FORMATS) {
            ImageReader reader = ImageIO.getImageReadersByFormatName(format).next();

            if (reader.getOriginatingProvider().canDecodeInput(input)) {
                return reader;
            }
        }

        throw new InvalidPhotoException();
    }

    /** Takes the middle, and never makes a small picture larger. */
    private static BufferedImage cut(BufferedImage picture) {
        int side = Math.min(picture.getWidth(), picture.getHeight());
        int newSide = Math.min(side, MAX_SIDE);

        Image middle = picture.getSubimage(
                        (picture.getWidth() - side) / 2, (picture.getHeight() - side) / 2, side, side)
                .getScaledInstance(newSide, newSide, Image.SCALE_AREA_AVERAGING);

        BufferedImage square = new BufferedImage(newSide, newSide, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = square.createGraphics();

        // A JPEG cannot be transparent.
        canvas.drawImage(middle, 0, 0, Color.WHITE, null);
        canvas.dispose();

        return square;
    }

    private static byte[] write(BufferedImage picture) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(QUALITY);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ImageOutputStream output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(picture, null, null), settings);
        } finally {
            writer.dispose();
        }

        return bytes.toByteArray();
    }
}
