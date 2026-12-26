package com.veryplace.account.internal.photo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class SquarePictureTests {

    @ParameterizedTest
    @CsvSource({
        "jpeg, 1024, 1024, 512",
        "png, 1024, 1024, 512",
        "jpeg, 2048, 1000, 512",
        "png, 700, 2048, 512",
        // A small picture does not get larger, because it would only look worse.
        "jpeg, 96, 96, 96",
        "png, 300, 40, 40"
    })
    void makesASmallSquareJpeg(String format, int width, int height, int side) {
        byte[] square = square(TestPictures.draw(format, width, height, Color.BLUE));

        BufferedImage picture = TestPictures.read(square);
        assertThat(picture.getWidth()).isEqualTo(side);
        assertThat(picture.getHeight()).isEqualTo(side);
        assertThat(square).startsWith(0xFF, 0xD8, 0xFF);
        assertLooksLike(picture, side / 2, side / 2, Color.BLUE);
    }

    @Test
    void takesTheMiddle() {
        BufferedImage picture = TestPictures.read(square(TestPictures.drawBlueMiddle(1600, 900)));

        assertLooksLike(picture, 4, 256, Color.BLUE);
        assertLooksLike(picture, 256, 256, Color.BLUE);
        assertLooksLike(picture, 507, 256, Color.BLUE);
    }

    @Test
    void aTransparentPictureGetsAWhiteBackground() {
        byte[] transparent = TestPictures.draw("png", 600, 600, new Color(0, 0, 0, 0));

        assertLooksLike(TestPictures.read(square(transparent)), 100, 100, Color.WHITE);
    }

    /** Cameras write the place and the time into the file. */
    @Test
    void keepsNothingButThePicture() {
        byte[] photo = withNote(TestPictures.draw("jpeg", 600, 600, Color.BLUE), "Taken in Goa, 15.2993 N");
        assertThat(textOf(photo)).contains("15.2993 N");

        assertThat(textOf(square(photo))).doesNotContain("Goa", "15.2993");
    }

    @ParameterizedTest
    @MethodSource("wrongFiles")
    void refusesEverythingElse(byte[] content) {
        assertThatThrownBy(() -> square(content)).isInstanceOf(InvalidPhotoException.class);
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
                Named.of("too wide", TestPictures.draw("png", 2049, 10, Color.BLUE)),
                Named.of("too high", TestPictures.draw("jpeg", 10, 2049, Color.BLUE)),
                Named.of("a small file with a huge picture", pngThatSaysItIsHuge()));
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

    private static byte[] square(byte[] content) {
        return SquarePicture.from(new ByteArrayInputStream(content));
    }

    private static String textOf(byte[] content) {
        return new String(content, StandardCharsets.ISO_8859_1);
    }

    /** A JPEG changes every color a little. */
    private static void assertLooksLike(BufferedImage picture, int x, int y, Color expected) {
        Color color = new Color(picture.getRGB(x, y));

        assertThat(Math.abs(color.getRed() - expected.getRed())).isLessThan(12);
        assertThat(Math.abs(color.getGreen() - expected.getGreen())).isLessThan(12);
        assertThat(Math.abs(color.getBlue() - expected.getBlue())).isLessThan(12);
    }
}
