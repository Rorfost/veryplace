"use client";

import { useEffect, useRef } from "react";
import { cn } from "cn";
import { itemIcons } from "@/components/item-kinds";

export type FanLeaf = {
    name: string;
    /** An icon or a letter on the leaf. It is pale until the leaf is filled. */
    thing: React.ReactNode;
    /** The fan opens a little more with every leaf that is filled. */
    isFilled: boolean;
};

/** From the leaf at the back to the one at the front. Always four, so no leaf is empty. */
export type FanLeaves = [FanLeaf, FanLeaf, FanLeaf, FanLeaf];

/** The angles of the logo, from the leaf at the back to the one at the front. */
const ANGLES = [-31, -10.4, 10.4, 31];

const leafColors = [
    "fill-leaf-1 text-leaf-1-foreground",
    "fill-leaf-2 text-leaf-2-foreground",
    "fill-leaf-3 text-leaf-3-foreground",
    "fill-leaf-4 text-leaf-4-foreground",
];

/* The sheets of the logo when they stand upright, in a box that is 30 wide and 98 high. */
export const SHEET =
    "M0.22 6.21A6 6 0 0 1 6.21 0L23.79 0A6 6 0 0 1 29.78 6.21L26.99 86.42A12 12 0 0 1 15 98A12 12 0 0 1 3.01 86.42Z";
export const FRONT_SHEET =
    "M0.22 6.21A6 6 0 0 1 6.21 0L14.58 0L20.5 9.1L29.47 15.16L26.99 86.42A12 12 0 0 1 15 98A12 12 0 0 1 3.01 86.42Z";
export const FOLD =
    "M14.58 0A2.2 2.2 0 0 1 16.15 0.66L28.84 13.54A2.2 2.2 0 0 1 29.47 15.16L18.29 14.32A4.2 4.2 0 0 1 14.24 9.81Z";
const LINES = "M8.63 41L21.37 41M9.06 53L15.6 53";

/** With every leaf filled, the fan is this much wider than the logo. */
const EXTRA_OPENING = 0.2;

/** The kinds of things that have their own leaf. */
export type FanKind = "note" | "task" | "link" | "file";

type FanProps = {
    /**
     * The steps of a form. Without them, the fan shows the four kinds of things and is as wide as
     * the logo.
     */
    leaves?: FanLeaves;
    /** The name of the leaf that stands out of the fan, because it is the one that matters now. */
    raised?: string;
    /** A new value lets the fan say "no" once, after something in a form was wrong. */
    problem?: React.Key;
    /** The width of one leaf, such as "[--leaf:6rem]". The fan is about 3.5 leaves wide. */
    className: string;
};

/**
 * The logo as a large thing in the page: every kind of thing is a leaf, and one point holds them
 * all. It is a picture only, so say the same in words next to it.
 */
export function Fan({ leaves, raised, problem, className }: FanProps) {
    const fan = useRef<HTMLDivElement>(null);
    useLeanToPointer(fan);

    const shown = leaves ?? thingLeaves(true);

    return (
        <div
            ref={fan}
            aria-hidden="true"
            className={cn("fan", className)}
            style={
                {
                    "--open": leaves ? opening(leaves) : 1,
                } as React.CSSProperties
            }
        >
            <div
                key={problem}
                className={cn(
                    "size-full",
                    problem
                        ? "motion-safe:animate-refuse"
                        : "motion-safe:fan-opens",
                )}
            >
                <div className="fan-leaves">
                    {shown.map((leaf, index) => {
                        const isFront = index === shown.length - 1;

                        return (
                            <span
                                key={leaf.name}
                                data-up={leaf.name === raised}
                                className={cn("fan-leaf", leafColors[index])}
                                style={
                                    {
                                        "--angle": `${ANGLES[index]}deg`,
                                        "--layer": index,
                                    } as React.CSSProperties
                                }
                            >
                                <Sheet isFront={isFront} />

                                <span
                                    className={cn(
                                        "relative transition-[opacity,scale] duration-500 ease-settle motion-reduce:transition-none",
                                        !leaf.isFilled && "scale-85 opacity-35",
                                    )}
                                >
                                    {leaf.thing}
                                </span>
                            </span>
                        );
                    })}
                </div>
            </div>
        </div>
    );
}

/** The four kinds of things, in the order of the first words on the home page. */
export function thingLeaves(isFilled: boolean): FanLeaves {
    function leafOf(kind: FanKind): FanLeaf {
        const Icon = itemIcons[kind];

        return { name: kind, thing: <Icon />, isFilled };
    }

    return [leafOf("note"), leafOf("task"), leafOf("link"), leafOf("file")];
}

function opening(leaves: FanLeaves) {
    const filled = leaves.filter(({ isFilled }) => isFilled).length;

    return 1 + EXTRA_OPENING * (filled / leaves.length);
}

/** The shape of one leaf. The one at the front has a folded corner and text, like in the logo. */
function Sheet({ isFront }: { isFront: boolean }) {
    return (
        <svg viewBox="0 0 30 98" className="fan-sheet">
            <path d={isFront ? FRONT_SHEET : SHEET} />

            {isFront && (
                <>
                    <path
                        d={FOLD}
                        transform="translate(-0.9 0.9)"
                        className="fill-(--vp-leaf-shade)"
                    />
                    <path d={FOLD} className="fill-leaf-fold" />
                    <path
                        d={LINES}
                        strokeWidth={4.4}
                        strokeLinecap="round"
                        className="stroke-leaf-lines"
                    />
                </>
            )}
        </svg>
    );
}

/*
 * The idea of a flat thing that leans to the pointer, with parts at different depths, is from
 * "TiltedCard" in React Bits (https://reactbits.dev, by David Haz).
 */
function useLeanToPointer(fan: React.RefObject<HTMLElement | null>) {
    useEffect(() => {
        const hasMouse = window.matchMedia(
            "(hover: hover) and (prefers-reduced-motion: no-preference)",
        );

        if (!hasMouse.matches) {
            return;
        }

        function lean({ clientX, clientY }: PointerEvent) {
            const style = fan.current?.style;

            // From -1 to 1, with 0 in the middle of the window
            style?.setProperty(
                "--lean-x",
                String((clientX / window.innerWidth) * 2 - 1),
            );
            style?.setProperty(
                "--lean-y",
                String((clientY / window.innerHeight) * 2 - 1),
            );
        }

        window.addEventListener("pointermove", lean, { passive: true });

        return () => window.removeEventListener("pointermove", lean);
    }, [fan]);
}
