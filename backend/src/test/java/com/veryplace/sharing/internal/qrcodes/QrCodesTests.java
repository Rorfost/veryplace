package com.veryplace.sharing.internal.qrcodes;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Our QR codes look different from plain ones, so these tests check that a camera still reads them. */
class QrCodesTests {

    private static final String LINK = "https://veryplace.example/s/k7m2xq9r";
    private static final String LONG_LINK = "https://veryplace.example/s/k7m2xq9rbtw4hd6npzc3fv";

    @ParameterizedTest
    @CsvSource({
        // The whole picture, as in a print file.
        LINK + ", 1024, 0",
        LONG_LINK + ", 1024, 0",
        // Small on a photo, straight and turned.
        LINK + ", 200, 0",
        LINK + ", 200, 7",
        LINK + ", 200, 25",
        LINK + ", 200, 180",
        LONG_LINK + ", 200, 0",
        LONG_LINK + ", 200, 7",
        LONG_LINK + ", 200, 25",
        LONG_LINK + ", 200, 180",
        // The address of a developer, and a very long one.
        "http://localhost:3000/s/k7m2xq9r, 200, 0",
        "https://a-very-long-name-for-a-test-server.veryplace.example/s/k7m2xq9rbtw4hd6npzc3fv, 260, 0"
    })
    void aCameraReadsTheLink(String link, int size, int degrees) throws Exception {
        BufferedImage picture = png(link);

        assertThat(QrCodeReader.read(photoOf(picture, size, degrees))).isEqualTo(link);
    }

    @Test
    void aPngIsLargeEnoughForPrinting() throws Exception {
        BufferedImage picture = png(LINK);

        assertThat(picture.getWidth()).isEqualTo(1024);
        assertThat(picture.getHeight()).isEqualTo(1024);
    }

    /** Readers need an empty border. Without it, the code does not work on a dark poster. */
    @Test
    void hasAWhiteBorder() throws Exception {
        BufferedImage picture = png(LINK);
        int border = 4 * 1024 / QrCodeDrawing.of(LINK).fullWidth() - 1;

        for (int along = 0; along < 1024; along++) {
            assertThat(picture.getRGB(along, border)).isEqualTo(Color.WHITE.getRGB());
            assertThat(picture.getRGB(border, along)).isEqualTo(Color.WHITE.getRGB());
            assertThat(picture.getRGB(along, 1023 - border)).isEqualTo(Color.WHITE.getRGB());
            assertThat(picture.getRGB(1023 - border, along)).isEqualTo(Color.WHITE.getRGB());
        }
    }

    @Test
    void anSvgHasOnlyShapes() throws Exception {
        Document svg = svg(LINK);
        Set<String> names = new HashSet<>();
        var elements = svg.getElementsByTagName("*");

        for (int i = 0; i < elements.getLength(); i++) {
            names.add(elements.item(i).getNodeName());
        }

        assertThat(names).containsExactlyInAnyOrder("svg", "path");
    }

    /** Both formats must look the same, so we draw the shapes of the SVG and read them. */
    @Test
    void aCameraReadsTheShapesOfTheSvg() throws Exception {
        Document svg = svg(LINK);
        Element root = svg.getDocumentElement();
        String[] box = root.getAttribute("viewBox").split(" ");
        double scale = 1024 / Double.parseDouble(box[2]);

        var picture = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = picture.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 1024, 1024);
        graphics.scale(scale, scale);
        graphics.translate(-Double.parseDouble(box[0]), -Double.parseDouble(box[1]));

        var paths = root.getElementsByTagName("path");

        // The first shape is the white background.
        for (int i = 1; i < paths.getLength(); i++) {
            var path = (Element) paths.item(i);

            // Only the leaves of the icon have this, and a reader does not need them.
            if (path.getAttribute("transform").isEmpty()) {
                new ColoredPath(path.getAttribute("fill"), path.getAttribute("d")).fill(graphics);
            }
        }

        graphics.dispose();

        assertThat(QrCodeReader.read(picture)).isEqualTo(LINK);
    }

    private static BufferedImage png(String link) throws Exception {
        return ImageIO.read(QrCodes.answer(link, QrCodeFormat.PNG).getBody().getInputStream());
    }

    private static Document svg(String link) throws Exception {
        var picture = QrCodes.answer(link, QrCodeFormat.SVG).getBody().getInputStream();

        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(picture);
    }

    /** The code on a gray table. */
    private static BufferedImage photoOf(BufferedImage picture, int size, int degrees) {
        int width = size * 2;
        var photo = new BufferedImage(width, width, BufferedImage.TYPE_INT_RGB);

        Graphics2D graphics = photo.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setColor(Color.LIGHT_GRAY);
        graphics.fillRect(0, 0, width, width);
        graphics.rotate(Math.toRadians(degrees), size, size);
        graphics.drawImage(picture, size / 2, size / 2, size, size, null);
        graphics.dispose();

        return photo;
    }
}
