"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { CopyTile } from "./copy-tile";
import { Example } from "./section";

// Tailwind finds class names by reading the code, so each one is written in full.
const corners = [
    ["rounded-sm", "Checkboxes"],
    ["rounded-md", "Small marks"],
    ["rounded-lg", "Buttons, inputs"],
    ["rounded-xl", "Areas, menus"],
    ["rounded-2xl", "Large areas"],
];

const heights = [
    ["h-button-sm", "In a list"],
    ["h-button", "Buttons. Inputs have h-control"],
    ["h-button-lg", "The one main action"],
];

const motions = [
    ["animate-appear", "Something new on the page"],
    ["animate-rise", "A line of large words"],
    ["animate-refuse", "Not possible"],
    ["animate-breathe", "Still working"],
    ["animate-fall", "A leaf that is broken"],
];

const tile = "flex w-full flex-col items-start gap-2 p-2.5";
const nameOf = "font-mono text-xs";

/** Corners and heights. */
export function SizeExamples() {
    return (
        <>
            <Example title="Corners">
                <ul className="grid grid-cols-2 gap-1 @xl:grid-cols-5">
                    {corners.map(([name, use]) => (
                        <li key={name}>
                            <CopyTile text={name} className={tile}>
                                <span
                                    className={`h-12 w-full border border-input bg-card ${name}`}
                                />
                                <Words name={name} use={use} />
                            </CopyTile>
                        </li>
                    ))}
                </ul>
            </Example>

            <Example title="Heights: 30, 36 and 40 px for a mouse, 36, 40 and 44 px for a finger">
                <ul className="grid gap-1 @xl:grid-cols-3">
                    {heights.map(([name, use]) => (
                        <li key={name}>
                            <CopyTile text={name} className={tile}>
                                <span
                                    className={`w-full rounded-lg bg-soft ${name}`}
                                />
                                <Words name={name} use={use} />
                            </CopyTile>
                        </li>
                    ))}
                </ul>
            </Example>
        </>
    );
}

/** Each movement plays again after a click. */
export function MotionExamples() {
    const [round, setRound] = useState(0);

    return (
        <>
            <Button
                variant="outline"
                onClick={() => setRound(round + 1)}
                className="mb-3"
            >
                Play again
            </Button>
            <ul className="grid grid-cols-2 gap-1 @xl:grid-cols-5">
                {motions.map(([name, use]) => (
                    <li key={name}>
                        <CopyTile text={name} className={tile}>
                            <span className="flex h-14 w-full items-center overflow-hidden rounded-lg bg-muted px-3">
                                <span
                                    key={round}
                                    className={`h-6 w-10 rounded-md bg-primary motion-reduce:animate-none ${name}`}
                                />
                            </span>
                            <Words name={name} use={use} />
                        </CopyTile>
                    </li>
                ))}
            </ul>
        </>
    );
}

function Words({ name, use }: { name: string; use: string }) {
    return (
        <span className="text-sm leading-snug">
            <span translate="no" className={nameOf}>
                {name}
            </span>
            <span className="block text-muted-foreground">{use}</span>
        </span>
    );
}
