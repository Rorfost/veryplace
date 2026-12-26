package com.veryplace.sharing.internal.qrcodes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * One shape of a picture. SVG and PNG use the same shapes, so both look the same.
 *
 * @param path the form of the shape, as in SVG. Only the commands M, L, Q, C and Z work here, with capital letters
 * @param x moves the shape to the right
 * @param y moves the shape down
 * @param scale makes the shape larger or smaller
 */
record ColoredPath(String color, String path, double x, double y, double scale) {

    private static final Pattern COMMAND = Pattern.compile("([MLQCZ])([^MLQCZ]*)");

    ColoredPath(String color, String path) {
        this(color, path, 0, 0, 1);
    }

    ColoredPath moveTo(double newX, double newY, double newScale) {
        return new ColoredPath(color, path, newX, newY, newScale);
    }

    String toSvg() {
        String transform = scale == 1
                ? ""
                : String.format(Locale.ROOT, " transform=\"translate(%.3f %.3f) scale(%.5f)\"", x, y, scale);

        return "<path fill=\"" + color + "\"" + transform + " d=\"" + path + "\"/>";
    }

    void fill(Graphics2D graphics) {
        var position = new AffineTransform(scale, 0, 0, scale, x, y);

        graphics.setColor(Color.decode(color));
        graphics.fill(position.createTransformedShape(toShape()));
    }

    private Path2D toShape() {
        var shape = new Path2D.Double();

        COMMAND.matcher(path).results().forEach(command -> add(shape, command));

        return shape;
    }

    private static void add(Path2D shape, MatchResult command) {
        double[] n = Stream.of(command.group(2).split("[ ,]"))
                .filter(number -> !number.isEmpty())
                .mapToDouble(Double::parseDouble)
                .toArray();

        switch (command.group(1)) {
            case "M" -> shape.moveTo(n[0], n[1]);
            case "L" -> shape.lineTo(n[0], n[1]);
            case "Q" -> shape.quadTo(n[0], n[1], n[2], n[3]);
            case "C" -> shape.curveTo(n[0], n[1], n[2], n[3], n[4], n[5]);
            default -> shape.closePath();
        }
    }
}
