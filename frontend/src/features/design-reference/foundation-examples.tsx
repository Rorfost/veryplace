"use client";

import { useState } from "react";
import { BookmarkIcon, FileTextIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { ItemRow } from "@/components/item-row";
import { Leaf, Shelf } from "@/components/leaf";
import { Logo, LogoSymbol } from "@/components/logo";
import { Input } from "@/components/ui/input";
import { CopyTile } from "./copy-tile";
import { Example } from "./section";

// Tailwind finds class names by reading the code, so each one is written in full.
const typeSizes = [
    {
        name: "text-6xl",
        use: "First words of the home page",
        className: "font-display text-6xl font-bold",
    },
    {
        name: "text-5xl",
        use: "Large words, such as in a message",
        className: "font-display text-5xl font-bold",
    },
    {
        name: "text-4xl",
        use: "Largest title in the app",
        className: "font-display text-4xl font-bold",
    },
    {
        name: "text-3xl",
        use: "Page title",
        className: "font-display text-3xl font-bold",
    },
    {
        name: "text-2xl",
        use: "Section title",
        className: "font-display text-2xl font-bold",
    },
    {
        name: "text-xl",
        use: "Dialog title",
        className: "font-display text-xl font-bold",
    },
    { name: "text-lg", use: "First paragraph", className: "text-lg" },
    { name: "text-base", use: "Text, buttons, inputs", className: "text-base" },
    { name: "text-sm", use: "Help text, small buttons", className: "text-sm" },
];

export function LogoExamples() {
    return (
        <div className="flex flex-wrap items-center gap-6">
            <Logo className="h-10 w-auto max-w-full" />
            <LogoSymbol className="h-10 w-auto" />
        </div>
    );
}

export function LeafExamples() {
    return (
        <>
            <Example title="On a line: it is here, nothing here yet, something does not work">
                <Shelf>
                    <Leaf>
                        <FileTextIcon />
                    </Leaf>
                    <Leaf position="low">
                        <FileTextIcon />
                    </Leaf>
                    <Leaf position="fallen">
                        <FileTextIcon />
                    </Leaf>
                </Shelf>
            </Example>

            <Example title="In front of an item in a list: soft, strong, warning">
                <div className="flex gap-3">
                    <IconBox icon={BookmarkIcon} />
                    <IconBox icon={BookmarkIcon} tone="strong" />
                    <IconBox icon={BookmarkIcon} tone="warning" />
                </div>
            </Example>

            <Example title="In a list: it works, it does not work anymore">
                <ul className="px-3">
                    <ItemRow
                        icon={BookmarkIcon}
                        href="/developers/design"
                        title="Photo course"
                        details="example.com"
                        side={["12 opens", "Today"]}
                    />
                    <ItemRow
                        icon={BookmarkIcon}
                        isQuiet
                        href="/developers/design"
                        title="Old timetable"
                        details="example.com"
                        side={["3 opens", "Expired"]}
                    />
                </ul>
            </Example>
        </>
    );
}

/** The words can be changed, to see how other ones look. */
export function TypeExamples() {
    const [words, setWords] = useState("In its very place");

    return (
        <>
            <div className="mb-5 max-w-sm">
                <Input
                    aria-label="Try your own words"
                    placeholder="Try your own words"
                    value={words}
                    maxLength={60}
                    onChange={({ target }) => setWords(target.value)}
                />
            </div>
            <ul className="-mx-2 flex flex-col">
                {typeSizes.map(({ name, use, className }) => (
                    <li key={name}>
                        <CopyTile
                            text={className}
                            className="flex w-full flex-col gap-0.5 p-2 md:flex-row md:items-baseline md:gap-6"
                        >
                            <span className="shrink-0 text-sm text-muted-foreground md:w-60">
                                {name}: {use}
                            </span>
                            <span
                                className={`min-w-0 wrap-anywhere tracking-tight ${className}`}
                            >
                                {words || "In its very place"}
                            </span>
                        </CopyTile>
                    </li>
                ))}
            </ul>
        </>
    );
}
