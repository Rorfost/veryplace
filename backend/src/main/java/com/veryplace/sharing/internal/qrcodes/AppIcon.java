package com.veryplace.sharing.internal.qrcodes;

import java.util.List;

/** Our small app icon, from "branding/app-icon/favicon.svg". It is 128 wide and high. */
final class AppIcon {

    static final double SIZE = 128;

    /** Where the leaves are on the icon. */
    private static final double LEAVES_X = 13.21;

    private static final double LEAVES_Y = 18;

    /** From the leaf at the back to the one at the front, and its folded corner. */
    private static final List<ColoredPath> LEAVES = List.of(
            new ColoredPath(
                    "#8496FF",
                    "M0.99 24.91C0.11 23.58 -0.18 21.94 0.17 20.39C0.53 18.83 1.5 17.49 2.87 16.67L17.53 7.86C18.9 7.04 20.54 6.81 22.08 7.23C23.62 7.64 24.92 8.67 25.69 10.07L63.32 78.89C66.21 84.18 64.42 90.81 59.25 93.91C54.08 97.01 47.39 95.49 44.08 90.45Z"),
            new ColoredPath(
                    "#4358E8",
                    "M25.23 10.24C24.88 8.68 25.18 7.05 26.06 5.72C26.94 4.39 28.32 3.48 29.89 3.19L46.71 0.1C48.28 -0.19 49.9 0.18 51.19 1.11C52.49 2.04 53.35 3.46 53.57 5.04L64.59 82.7C65.44 88.67 61.43 94.24 55.5 95.33C49.57 96.42 43.83 92.63 42.51 86.75Z"),
            new ColoredPath(
                    "#8FDCF5",
                    "M53.36 5.04C53.58 3.46 54.44 2.04 55.74 1.1C57.04 0.17 58.66 -0.19 60.23 0.1L77.04 3.19C78.61 3.48 79.99 4.39 80.87 5.72C81.75 7.05 82.05 8.68 81.7 10.24L64.43 86.75C63.11 92.63 57.37 96.42 51.44 95.33C45.51 94.24 41.5 88.67 42.35 82.7Z"),
            new ColoredPath(
                    "#F4F6FF",
                    "M81.24 10.02C82.01 8.63 83.31 7.61 84.85 7.2C86.38 6.79 88.02 7.02 89.38 7.84L96.39 12.05L96.77 22.66L101.23 32.24L63.3 90.66C59.86 95.96 52.84 97.58 47.43 94.33C42.01 91.08 40.15 84.11 43.22 78.59Z"),
            new ColoredPath(
                    "#AAB6FF",
                    "M96.39 12.05C96.88 12.35 97.24 12.83 97.37 13.39L101.52 30.56C101.66 31.14 101.55 31.74 101.23 32.24L92.29 25.91C91.35 25.3 90.7 24.34 90.49 23.24C90.28 22.15 90.53 21.01 91.17 20.1Z"));

    private AppIcon() {}

    /** The leaves without the background. */
    static List<ColoredPath> leavesAt(double x, double y, double scale) {
        return LEAVES.stream()
                .map(leaf -> leaf.moveTo(x + LEAVES_X * scale, y + LEAVES_Y * scale, scale))
                .toList();
    }
}
