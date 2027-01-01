"use client";

import { useEffect, useRef, useState } from "react";
import { ChoiceGroup } from "@/components/ui/choice-group";
import {
    type ColorFormat,
    colorFormats,
    readColor,
    writeColor,
} from "@/lib/color";
import { CopyTile } from "./copy-tile";
import { Example, ThemePair } from "./section";

// Tailwind finds class names by reading the code, so each one is written in full.
const colorGroups = [
    {
        title: "Backgrounds",
        colors: ["bg-background", "bg-card", "bg-popover", "bg-muted"],
    },
    {
        title: "Text and lines",
        colors: [
            "bg-foreground",
            "bg-muted-foreground",
            "bg-link",
            "bg-border",
            "bg-input",
            "bg-ring",
        ],
    },
    {
        title: "Actions",
        colors: [
            "bg-primary",
            "bg-primary-hover",
            "bg-secondary",
            "bg-secondary-hover",
            "bg-destructive",
            "bg-destructive-hover",
            "bg-soft",
            "bg-mark",
        ],
    },
    {
        title: "Brand",
        colors: [
            "bg-leaf-1",
            "bg-leaf-2",
            "bg-leaf-3",
            "bg-leaf-4",
            "bg-brand",
            "bg-sky",
        ],
    },
    {
        title: "Messages",
        colors: [
            "bg-error",
            "bg-error-soft",
            "bg-success",
            "bg-success-soft",
            "bg-warning",
            "bg-warning-soft",
            "bg-info",
            "bg-info-soft",
        ],
    },
];

const formats = [...colorFormats, "Class"] as const;

type Format = ColorFormat | "Class";

/** Every color in both themes. A click copies it in the chosen format. */
export function ColorExamples() {
    const [format, setFormat] = useState<Format>("HEX");

    return (
        <>
            <ChoiceGroup
                aria-label="What a click copies"
                options={formats.map((value) => ({ value, label: value }))}
                value={format}
                onValueChange={setFormat}
                className="mb-4"
            />

            <ThemePair>
                {colorGroups.map(({ title, colors }) => (
                    <Example key={title} title={title}>
                        <ul className="-mx-2 grid grid-cols-2 gap-x-2 @sm:grid-cols-3">
                            {colors.map((color) => (
                                <li key={color}>
                                    <Swatch color={color} format={format} />
                                </li>
                            ))}
                        </ul>
                    </Example>
                ))}
            </ThemePair>
        </>
    );
}

function Swatch({ color, format }: { color: string; format: Format }) {
    const square = useRef<HTMLSpanElement>(null);
    const [shown, setShown] = useState("");

    // The browser knows the color, so this page never has an old one.
    useEffect(() => {
        const found = readColor(
            getComputedStyle(square.current!).backgroundColor,
        );

        setShown(
            format === "Class" || !found ? color : writeColor(found, format),
        );
    }, [color, format]);

    return (
        <CopyTile
            text={shown}
            className="group flex w-full min-w-0 items-center gap-2.5 p-2"
        >
            <span
                ref={square}
                className={`size-8 shrink-0 rounded-md border transition-transform duration-150 group-hover:scale-110 motion-reduce:transition-none ${color}`}
            />
            <span className="min-w-0 text-sm leading-snug">
                <span className="block wrap-break-word">
                    {color.replace("bg-", "")}
                </span>
                <span
                    translate="no"
                    className="block truncate font-mono text-xs text-muted-foreground"
                >
                    {shown}
                </span>
            </span>
        </CopyTile>
    );
}
