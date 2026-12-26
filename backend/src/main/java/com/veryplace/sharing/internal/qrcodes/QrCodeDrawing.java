package com.veryplace.sharing.internal.qrcodes;

import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.ByteMatrix;
import com.google.zxing.qrcode.encoder.Encoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws a QR code in the look of VeryPlace: soft shapes in Navy, blue eyes, and our app icon in the middle. One square of
 * the code is 1 wide.
 *
 * <p>Cameras must still read it, so change the look only together with the tests. Gaps between the squares, thin lines
 * and light colors in the eyes all looked nice and made it hard to read.
 */
final class QrCodeDrawing {

    /** Readers need this much empty space around the code. */
    static final int MARGIN = 4;

    private static final String NAVY = "#1A2360";
    private static final String ULTRAMARINE = "#3048DC";
    private static final String WHITE = "#FFFFFF";

    /** The three large squares in the corners. A reader finds the code with them. */
    private static final int EYE = 7;

    /** How much of the width the icon takes. It hides less than one tenth of the squares, and a reader can lose more. */
    private static final double ICON_SHARE = 0.27;

    /** How round a corner is. With 0.5, a single square would be almost a circle. */
    private static final double ROUND = 0.4;

    private final ByteMatrix squares;
    private final int width;
    private final int iconStart;
    private final int iconEnd;
    private final List<ColoredPath> paths = new ArrayList<>();

    private QrCodeDrawing(ByteMatrix squares) {
        this.squares = squares;
        this.width = squares.getWidth();

        // The width of a code is always odd. An odd hole is exactly in the middle.
        int hole = (int) Math.round(width * ICON_SHARE) | 1;
        this.iconStart = (width - hole) / 2;
        this.iconEnd = iconStart + hole;
    }

    static QrCodeDrawing of(String text) {
        try {
            // With the highest level, up to 30% of the code can be missing. The icon needs a part of this.
            var drawing = new QrCodeDrawing(
                    Encoder.encode(text, ErrorCorrectionLevel.H).getMatrix());
            drawing.draw();

            return drawing;
        } catch (WriterException exception) {
            throw new IllegalStateException("This link is too long for a QR code", exception);
        }
    }

    /** From the back to the front. */
    List<ColoredPath> paths() {
        return paths;
    }

    /** The width of the whole picture, with the empty space around the code. */
    int fullWidth() {
        return width + 2 * MARGIN;
    }

    private void draw() {
        drawSquares();
        drawEye(0, 0);
        drawEye(width - EYE, 0);
        drawEye(0, width - EYE);
        drawIcon();
    }

    /** One shape for all squares, so there are no thin lines between them. */
    private void drawSquares() {
        var path = new StringBuilder();

        for (int y = 0; y < width; y++) {
            for (int x = 0; x < width; x++) {
                if (isDark(x, y)) {
                    int end = x;

                    while (isDark(end, y)) {
                        end++;
                    }

                    path.append(row(x, end, y));
                    x = end;
                }
            }
        }

        paths.add(new ColoredPath(NAVY, path.toString()));
    }

    /** Dark squares next to each other. A corner is round when there is no dark square above or below it. */
    private String row(int start, int end, int y) {
        return box(
                start,
                y,
                end - start,
                1,
                isDark(start, y - 1) ? 0 : ROUND,
                isDark(end - 1, y - 1) ? 0 : ROUND,
                isDark(end - 1, y + 1) ? 0 : ROUND,
                isDark(start, y + 1) ? 0 : ROUND);
    }

    private void drawEye(int x, int y) {
        paths.add(new ColoredPath(NAVY, box(x, y, EYE, 2.3)));
        paths.add(new ColoredPath(WHITE, box(x + 1, y + 1, EYE - 2, 1.5)));
        paths.add(new ColoredPath(ULTRAMARINE, box(x + 2, y + 2, EYE - 4, 0.9)));
    }

    private void drawIcon() {
        double start = iconStart + 0.5;
        double iconWidth = iconEnd - iconStart - 1.0;

        paths.add(new ColoredPath(NAVY, box(start, start, iconWidth, iconWidth * 0.25)));
        paths.addAll(AppIcon.leavesAt(start, start, iconWidth / AppIcon.SIZE));
    }

    /** False for the eyes and the icon, because we draw them in another way. */
    private boolean isDark(int x, int y) {
        boolean isOutside = x < 0 || y < 0 || x >= width || y >= width;

        return !isOutside && !isInEye(x, y) && !isUnderIcon(x, y) && squares.get(x, y) == 1;
    }

    private boolean isInEye(int x, int y) {
        boolean isLeft = x < EYE;
        boolean isTop = y < EYE;

        return isLeft && isTop || x >= width - EYE && isTop || isLeft && y >= width - EYE;
    }

    private boolean isUnderIcon(int x, int y) {
        return x >= iconStart && x < iconEnd && y >= iconStart && y < iconEnd;
    }

    private static String box(double x, double y, double size, double round) {
        return box(x, y, size, size, round, round, round, round);
    }

    /** The four corners start at the top left and go around like a clock. */
    private static String box(
            double x,
            double y,
            double boxWidth,
            double height,
            double topLeft,
            double topRight,
            double bottomRight,
            double bottomLeft) {
        double right = x + boxWidth;
        double bottom = y + height;

        return "M" + point(x + topLeft, y)
                + "L" + point(right - topRight, y)
                + corner(topRight, right, y, right, y + topRight)
                + "L" + point(right, bottom - bottomRight)
                + corner(bottomRight, right, bottom, right - bottomRight, bottom)
                + "L" + point(x + bottomLeft, bottom)
                + corner(bottomLeft, x, bottom, x, bottom - bottomLeft)
                + "L" + point(x, y + topLeft)
                + corner(topLeft, x, y, x + topLeft, y)
                + "Z";
    }

    private static String corner(double round, double x, double y, double endX, double endY) {
        return round == 0 ? "" : "Q" + point(x, y) + " " + point(endX, endY);
    }

    /** Short numbers, such as 4.6 and 7, because a code has thousands of them. */
    private static String point(double x, double y) {
        return number(x) + " " + number(y);
    }

    private static String number(double value) {
        return value == Math.rint(value)
                ? String.valueOf((int) value)
                : String.format(Locale.ROOT, "%.2f", value).replaceAll("0$", "");
    }
}
