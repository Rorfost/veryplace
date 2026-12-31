package com.veryplace.files.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.common.TestPictures;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

class SmallPicturesTests {

    @Test
    void aLargePictureBecomesSmallAndASmallOneStays() throws IOException {
        assertThat(sizeOf(draw(TestPictures.draw("png", 3000, 1500, Color.BLUE))))
                .isEqualTo("720x360");
        assertThat(sizeOf(draw(TestPictures.draw("jpeg", 400, 4000, Color.BLUE))))
                .isEqualTo("144x1440");
        assertThat(sizeOf(draw(TestPictures.draw("png", 90, 60, Color.BLUE)))).isEqualTo("90x60");
    }

    @Test
    void aFileThatIsNoPictureHasNone() throws IOException {
        assertThat(SmallPictures.draw(new ByteArrayResource("<svg/>".getBytes(StandardCharsets.UTF_8))))
                .isEmpty();
        assertThat(SmallPictures.draw(new ByteArrayResource(new byte[] {(byte) 0xFF, (byte) 0xD8, 1})))
                .isEmpty();
    }

    /** The phone saves the picture lying on its side, and only says how it was held. */
    @Test
    void turnsAPhotoThatSomebodyTookWithAPhoneHeldUp() throws IOException {
        byte[] lying = drawRedLeftHalf(200, 100);

        BufferedImage turned = TestPictures.read(draw(withOrientation(lying, 6)));

        assertThat(turned.getWidth()).isEqualTo(100);
        assertThat(turned.getHeight()).isEqualTo(200);
        // What was on the left is at the top now.
        TestPictures.assertLooksLike(turned, 50, 20, Color.RED);
        TestPictures.assertLooksLike(turned, 50, 180, Color.BLUE);

        BufferedImage onItsHead = TestPictures.read(draw(withOrientation(lying, 3)));
        TestPictures.assertLooksLike(onItsHead, 180, 50, Color.RED);

        BufferedImage otherSide = TestPictures.read(draw(withOrientation(lying, 8)));
        TestPictures.assertLooksLike(otherSide, 50, 180, Color.RED);
    }

    private static byte[] draw(byte[] original) throws IOException {
        return SmallPictures.draw(new ByteArrayResource(original)).orElseThrow();
    }

    private static String sizeOf(byte[] picture) {
        BufferedImage opened = TestPictures.read(picture);

        return opened.getWidth() + "x" + opened.getHeight();
    }

    private static byte[] drawRedLeftHalf(int width, int height) throws IOException {
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D canvas = picture.createGraphics();
        canvas.setColor(Color.BLUE);
        canvas.fillRect(0, 0, width, height);
        canvas.setColor(Color.RED);
        canvas.fillRect(0, 0, width / 2, height);
        canvas.dispose();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(picture, "jpeg", bytes);

        return bytes.toByteArray();
    }

    /** Puts the facts of a camera behind the first two bytes, like a phone does. */
    private static byte[] withOrientation(byte[] jpeg, int orientation) {
        ByteBuffer facts = ByteBuffer.allocate(36);
        facts.putShort((short) 0xFFE1).putShort((short) 34).put(new byte[] {'E', 'x', 'i', 'f', 0, 0});
        facts.put(new byte[] {'M', 'M'}).putShort((short) 42).putInt(8);
        facts.putShort((short) 1).putShort((short) 0x0112).putShort((short) 3).putInt(1);
        facts.putShort((short) orientation).putShort((short) 0).putInt(0);

        ByteBuffer all = ByteBuffer.allocate(jpeg.length + facts.capacity());
        all.put(jpeg, 0, 2).put(facts.array()).put(jpeg, 2, jpeg.length - 2);

        return all.array();
    }
}
