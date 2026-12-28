package com.veryplace.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class PicturesTests {

    private static final int MAX_SIDE = 2000;
    private static final int MAX_PIXELS = 1_000_000;

    @ParameterizedTest
    @CsvSource({"jpeg, 1000, 1000", "png, 1000, 1000", "jpeg, 2000, 500", "png, 10, 2000"})
    void opensAJpegOrAPngUpToTheLimits(String format, int width, int height) {
        assertThat(open(TestPictures.draw(format, width, height, Color.BLUE)))
                .hasValueSatisfying(picture -> assertSize(picture, width, height));
    }

    @ParameterizedTest
    @MethodSource("wrongFiles")
    void refusesEverythingElse(byte[] content) {
        assertThat(open(content)).isEmpty();
    }

    static Stream<Named<byte[]>> wrongFiles() {
        byte[] png = TestPictures.draw("png", 600, 600, Color.BLUE);

        return Stream.of(
                Named.of("nothing", new byte[0]),
                Named.of("text", "not a picture".getBytes(StandardCharsets.UTF_8)),
                // It can hold code.
                Named.of("SVG", "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(StandardCharsets.UTF_8)),
                Named.of("GIF", TestPictures.draw("gif", 600, 600, Color.BLUE)),
                Named.of("BMP", TestPictures.draw("bmp", 600, 600, Color.BLUE)),
                Named.of("half of a PNG", Arrays.copyOf(png, png.length / 2)),
                Named.of("only the start of a JPEG", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
                Named.of("too wide", TestPictures.draw("png", 2001, 10, Color.BLUE)),
                Named.of("too high", TestPictures.draw("jpeg", 10, 2001, Color.BLUE)),
                Named.of("too many pixels", TestPictures.draw("png", 1001, 1000, Color.BLUE)),
                Named.of("a small file with a huge picture", pngThatSaysItIsHuge()));
    }

    @ParameterizedTest
    @CsvSource({"600, 400", "300, 200", "60, 40"})
    void drawsAJpegInTheWantedSize(int width, int height) {
        byte[] jpeg = Pictures.drawJpeg(opened(TestPictures.draw("png", 600, 400, Color.BLUE)), width, height);

        assertThat(jpeg).startsWith(0xFF, 0xD8, 0xFF);
        assertSize(TestPictures.read(jpeg), width, height);
        TestPictures.assertLooksLike(TestPictures.read(jpeg), width / 2, height / 2, Color.BLUE);
    }

    @Test
    void aTransparentPictureGetsAWhiteBackground() {
        BufferedImage transparent = opened(TestPictures.draw("png", 600, 600, new Color(0, 0, 0, 0)));

        for (int side : new int[] {600, 300}) {
            BufferedImage jpeg = TestPictures.read(Pictures.drawJpeg(transparent, side, side));

            TestPictures.assertLooksLike(jpeg, 100, 100, Color.WHITE);
        }
    }

    /** Cameras write the place and the time into the file. */
    @Test
    void keepsNothingButThePicture() {
        byte[] photo = withNote(TestPictures.draw("jpeg", 600, 600, Color.BLUE), "Taken in Goa, 15.2993 N");
        assertThat(textOf(photo)).contains("15.2993 N");

        assertThat(textOf(Pictures.drawJpeg(opened(photo), 600, 600))).doesNotContain("Goa", "15.2993");
    }

    // Helpers

    private static Optional<BufferedImage> open(byte[] content) {
        return Pictures.open(new ByteArrayInputStream(content), MAX_SIDE, MAX_PIXELS);
    }

    private static BufferedImage opened(byte[] content) {
        return open(content).orElseThrow();
    }

    private static void assertSize(BufferedImage picture, int width, int height) {
        assertThat(picture.getWidth()).isEqualTo(width);
        assertThat(picture.getHeight()).isEqualTo(height);
    }

    /** The first bytes say 30,000 x 30,000 pixels. This would need 3 GB of memory. */
    private static byte[] pngThatSaysItIsHuge() {
        byte[] png = TestPictures.draw("png", 10, 10, Color.BLUE);
        byte[] side = {0, 0, 0x75, 0x30};
        System.arraycopy(side, 0, png, 16, 4);
        System.arraycopy(side, 0, png, 20, 4);

        return png;
    }

    /** Puts a text where a camera writes its details, right after the start of the file. */
    private static byte[] withNote(byte[] jpeg, String note) {
        byte[] text = note.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream photo = new ByteArrayOutputStream();

        photo.write(jpeg, 0, 2);
        photo.writeBytes(new byte[] {(byte) 0xFF, (byte) 0xE1, 0, (byte) (text.length + 2)});
        photo.writeBytes(text);
        photo.write(jpeg, 2, jpeg.length - 2);

        return photo.toByteArray();
    }

    private static String textOf(byte[] content) {
        return new String(content, StandardCharsets.ISO_8859_1);
    }
}
