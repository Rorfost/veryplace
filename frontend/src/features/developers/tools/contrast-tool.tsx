"use client";

import { useState } from "react";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { contrastOf, readColor, writeColor } from "@/lib/color";

/** The limits of WCAG. */
const rules = [
    { name: "Text", needs: 4.5 },
    { name: "Large text and icons", needs: 3 },
    { name: "Text, very strict", needs: 7 },
];

export function ContrastTool() {
    const [front, setFront] = useState("#ffffff");
    const [back, setBack] = useState("#3048dc");
    const colors = [readColor(front), readColor(back)] as const;
    const contrast =
        colors[0] && colors[1] ? contrastOf(colors[0], colors[1]) : null;

    return (
        <div className="grid gap-4 sm:grid-cols-2">
            <div className="flex flex-col gap-3">
                <ColorField label="Text" value={front} onChange={setFront} />
                <ColorField
                    label="Background"
                    value={back}
                    onChange={setBack}
                />
            </div>

            {contrast === null ? (
                <p role="status" className="self-center text-muted-foreground">
                    Write a color such as #3048dc or rgb(48, 72, 220).
                </p>
            ) : (
                <div>
                    <p
                        style={{ color: front, backgroundColor: back }}
                        className="rounded-lg border px-4 py-3"
                    >
                        <span className="font-display text-3xl font-bold tabular-nums">
                            {contrast.toFixed(2)}
                        </span>
                        <span className="block">In its very place</span>
                    </p>
                    <ul className="mt-2" aria-live="polite">
                        {rules.map(({ name, needs }) => (
                            <li
                                key={name}
                                className="flex justify-between gap-4 py-1 text-sm"
                            >
                                <span className="text-muted-foreground">
                                    {name}, at least {needs}
                                </span>
                                <span
                                    className={
                                        contrast >= needs
                                            ? "font-semibold text-success"
                                            : "font-semibold text-error"
                                    }
                                >
                                    {contrast >= needs ? "Good" : "Too weak"}
                                </span>
                            </li>
                        ))}
                    </ul>
                </div>
            )}
        </div>
    );
}

type ColorFieldProps = {
    label: string;
    value: string;
    onChange: (value: string) => void;
};

function ColorField({ label, value, onChange }: ColorFieldProps) {
    const color = readColor(value);

    return (
        <Field>
            <FieldLabel>{label}</FieldLabel>
            <div className="flex w-full gap-2">
                <Input
                    value={value}
                    spellCheck={false}
                    autoComplete="off"
                    className="font-mono"
                    onChange={({ target }) => onChange(target.value)}
                />
                <input
                    type="color"
                    aria-label={`Choose: ${label}`}
                    value={color ? writeColor(color, "HEX") : "#000000"}
                    onChange={({ target }) => onChange(target.value)}
                    className="h-control w-12 shrink-0 cursor-pointer rounded-lg border border-input bg-card p-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                />
            </div>
        </Field>
    );
}
