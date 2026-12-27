package com.veryplace.account.internal.photo;

import static com.veryplace.common.TestPictures.assertLooksLike;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.common.TestPictures;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Files that are no pictures are in the tests of {@link com.veryplace.common.Pictures}. */
class SquarePictureTests {

    @ParameterizedTest
    @CsvSource({
        "1024, 1024, 512",
        "2048, 2048, 512",
        "2048, 1000, 512",
        "700, 2048, 512",
        // A small picture does not get larger, because it would only look worse.
        "96, 96, 96",
        "300, 40, 40"
    })
    void makesASmallSquare(int width, int height, int side) {
        BufferedImage picture = TestPictures.read(square(TestPictures.draw("jpeg", width, height, Color.BLUE)));

        assertThat(picture.getWidth()).isEqualTo(side);
        assertThat(picture.getHeight()).isEqualTo(side);
        assertLooksLike(picture, side / 2, side / 2, Color.BLUE);
    }

    @Test
    void takesTheMiddle() {
        BufferedImage picture = TestPictures.read(square(TestPictures.drawBlueMiddle(1600, 900)));

        assertLooksLike(picture, 4, 256, Color.BLUE);
        assertLooksLike(picture, 256, 256, Color.BLUE);
        assertLooksLike(picture, 507, 256, Color.BLUE);
    }

    @ParameterizedTest
    @CsvSource({"2049, 10", "10, 2049"})
    void refusesAPictureThatIsTooLarge(int width, int height) {
        byte[] picture = TestPictures.draw("png", width, height, Color.BLUE);

        assertThatThrownBy(() -> square(picture)).isInstanceOf(InvalidPhotoException.class);
    }

    private static byte[] square(byte[] content) {
        return SquarePicture.from(new ByteArrayInputStream(content));
    }
}
