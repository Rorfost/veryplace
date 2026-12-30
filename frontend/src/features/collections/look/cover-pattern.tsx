import { cn } from "cn";
import { FOLD, FRONT_SHEET, SHEET } from "@/components/fan";
import type { Collection } from "../queries";

export type CoverPattern = NonNullable<
    NonNullable<Collection["cover"]>["pattern"]
>;

export const coverPatterns: { value: CoverPattern; label: string }[] = [
    { value: "FAN", label: "Fan" },
    { value: "FALLING", label: "Falling leaves" },
    { value: "ROW", label: "Row" },
    { value: "CIRCLE", label: "Circle" },
    { value: "WAVES", label: "Waves" },
    { value: "LEAF", label: "One leaf" },
];

/* A picture in a chat has this size. On a page, only the part in the middle is visible. */
const WIDTH = 1200;
const HEIGHT = 630;

/** The colors of the brand. A cover is a picture, so it looks the same in light and dark. */
const colors = {
    navy: "fill-(--vp-navy)",
    ink: "fill-(--vp-ink)",
    blue: "fill-(--vp-ultramarine)",
    violet: "fill-(--vp-periwinkle)",
    ice: "fill-(--vp-ice)",
    paper: "fill-(--vp-paper)",
};

type Color = keyof typeof colors;

/** @param x and y are the place of its lower end, and it turns around this point */
type LeafOnCover = {
    x: number;
    y: number;
    scale: number;
    angle: number;
    color: Color;
    /** How far the leaf is away from that point. */
    gap?: number;
};

type Drawing = { background: Color; leaves: LeafOnCover[]; hasFold?: boolean };

const pick = (from: Color[], index: number) => from[index % from.length];

const range = (count: number) => Array.from({ length: count }, (_, i) => i);

const drawings: Record<CoverPattern, Drawing> = {
    FAN: {
        background: "navy",
        leaves: range(11).map((i) => ({
            x: 600,
            y: 610,
            scale: 5,
            angle: -80 + i * 16,
            color: pick(["violet", "blue", "ice", "paper"], i),
        })),
    },
    FALLING: {
        background: "ice",
        leaves: [
            [110, 330, 2.6, 32, "blue"],
            [340, 575, 2.9, -28, "ink"],
            [420, 250, 2.1, 112, "paper"],
            [500, 470, 2.6, 58, "violet"],
            [800, 330, 2.9, -20, "ink"],
            [760, 560, 2.2, 97, "blue"],
            [930, 480, 2.8, 35, "paper"],
            [1190, 235, 2.4, -64, "blue"],
            [1130, 640, 2.7, 12, "violet"],
            [40, 640, 2.3, 70, "paper"],
            [590, 130, 2.2, -38, "blue"],
            [1000, 130, 2.3, 48, "violet"],
        ].map(
            ([x, y, scale, angle, color]) =>
                ({ x, y, scale, angle, color }) as LeafOnCover,
        ),
    },
    ROW: {
        background: "violet",
        leaves: range(13).map((i) => ({
            x: 36 + i * 94,
            y: 660 + [0, 70, 30, 100, 50][i % 5],
            scale: 4.6,
            angle: [4, -3, 6, -5, 2, -7][i % 6],
            color: pick(["ink", "paper", "blue", "ice"], i),
        })),
    },
    CIRCLE: {
        background: "blue",
        leaves: [170, 600, 1030].flatMap((x, circle) =>
            range(10).map((i) => ({
                x,
                y: 315,
                gap: 22,
                scale: 1.7,
                angle: i * 36 + circle * 18,
                color: pick(["paper", "ice", "violet"], i + circle),
            })),
        ),
    },
    WAVES: {
        background: "ink",
        // Upside down, because the round end of a leaf looks like a wave.
        leaves: (["blue", "violet", "ice", "paper"] as Color[]).flatMap(
            (color, row) =>
                range(12).map((i) => ({
                    x: i * 118 - (row % 2) * 59,
                    y: 150 + row * 92,
                    scale: 5,
                    angle: 180,
                    color,
                })),
        ),
    },
    LEAF: {
        background: "ice",
        hasFold: true,
        leaves: [{ x: 150, y: 545, scale: 9, angle: 66, color: "blue" }],
    },
};

/** One of our own covers, drawn with the leaves of the logo. It is a picture only. */
export function CoverDrawing({
    pattern,
    className,
}: {
    pattern: CoverPattern;
    className?: string;
}) {
    const { background, leaves, hasFold = false } = drawings[pattern];

    return (
        <svg
            aria-hidden="true"
            viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
            preserveAspectRatio="xMidYMid slice"
            className={cn("size-full", className)}
        >
            <rect
                width={WIDTH}
                height={HEIGHT}
                className={colors[background]}
            />

            {leaves.map(({ x, y, scale, angle, color, gap = 0 }, index) => (
                <g
                    key={index}
                    transform={`translate(${x} ${y}) rotate(${angle}) scale(${scale}) translate(-15 ${-98 - gap})`}
                >
                    <path
                        d={hasFold ? FRONT_SHEET : SHEET}
                        className={colors[color]}
                    />
                    {hasFold && (
                        <path d={FOLD} className="fill-(--vp-leaf-fold)" />
                    )}
                </g>
            ))}
        </svg>
    );
}
