package com.veryplace.sharing.internal.qrcodes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;

/** Pictures that open a link when somebody scans them. */
public final class QrCodes {

    /** Enough for a poster in A4. For anything larger, SVG is better. */
    private static final int PIXELS = 1024;

    private QrCodes() {}

    /** The answer to a request, with the right type of picture. */
    public static ResponseEntity<Resource> answer(String link, QrCodeFormat format) {
        QrCodeDrawing drawing = QrCodeDrawing.of(link);

        byte[] picture = switch (format) {
            case SVG -> toSvg(drawing).getBytes(StandardCharsets.UTF_8);
            case PNG -> toPng(drawing);
        };

        return ResponseEntity.ok().contentType(format.mediaType()).body(new ByteArrayResource(picture));
    }

    private static String toSvg(QrCodeDrawing drawing) {
        int width = drawing.fullWidth();
        int start = -QrCodeDrawing.MARGIN;

        String box = "%d %d %d %d".formatted(start, start, width, width);
        String background = "<path fill=\"#FFFFFF\" d=\"M%1$d %1$dh%2$dv%2$dh-%2$dz\"/>".formatted(start, width);
        String paths = drawing.paths().stream().map(ColoredPath::toSvg).collect(Collectors.joining());

        return "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%1$d\" height=\"%1$d\" viewBox=\"%2$s\">%3$s%4$s</svg>"
                .formatted(PIXELS, box, background, paths);
    }

    private static byte[] toPng(QrCodeDrawing drawing) {
        var picture = new BufferedImage(PIXELS, PIXELS, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = picture.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, PIXELS, PIXELS);

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        double scale = (double) PIXELS / drawing.fullWidth();
        graphics.scale(scale, scale);
        graphics.translate(QrCodeDrawing.MARGIN, QrCodeDrawing.MARGIN);

        drawing.paths().forEach(path -> path.fill(graphics));
        graphics.dispose();

        return save(picture);
    }

    private static byte[] save(BufferedImage picture) {
        var bytes = new ByteArrayOutputStream();

        try {
            ImageIO.write(picture, "png", bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        return bytes.toByteArray();
    }
}
