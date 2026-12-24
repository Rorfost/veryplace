import { WithFullStop } from "@/components/full-stop";
import { Logo } from "@/components/logo";
import { Tile, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";
import { Example } from "./section";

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
            "bg-highlight",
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

const typeSizes = [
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

const blocks: { color: BlockColor; drawings: TileName[] }[] = [
    { color: "cobalt", drawings: ["note", "file"] },
    { color: "ink", drawings: ["task", "bookmark"] },
    { color: "sky", drawings: ["link", "search"] },
    { color: "mist", drawings: ["code", "arrow"] },
    { color: "peach", drawings: ["person", "symbol"] },
    { color: "coral", drawings: ["note", "task"] },
];

export function LogoExamples() {
    return (
        <div className="flex flex-wrap items-center gap-6">
            <Logo className="h-9 w-auto max-w-full" />

            <div data-block="cobalt" className="p-4">
                <Logo tone="cloud" className="h-9 w-auto max-w-full" />
            </div>
        </div>
    );
}

export function TileExamples() {
    return (
        <>
            <Example title="Blocks: cobalt, ink, sky, mist, peach, coral">
                <div className="grid grid-cols-4 sm:grid-cols-6">
                    {blocks.flatMap(({ color, drawings }) =>
                        drawings.map((drawing) => (
                            <Tile
                                key={`${color} ${drawing}`}
                                color={color}
                                drawing={drawing}
                                className="aspect-square"
                            />
                        )),
                    )}
                </div>
            </Example>

            <Example title="Two states: mail with data-sealed, eye with data-closed, lock with data-open">
                <div className="grid grid-cols-6">
                    <Tile color="sky" drawing="mail" />
                    <Tile color="sky" drawing="mail" data-sealed="" />
                    <Tile color="mist" drawing="eye" />
                    <Tile color="mist" drawing="eye" data-closed="" />
                    <Tile color="ink" drawing="lock" />
                    <Tile color="ink" drawing="lock" data-open="" />
                </div>
            </Example>

            <Example title="Large words with the ball as the full stop">
                <p className="font-display text-4xl font-bold tracking-tight">
                    <WithFullStop>Find your place</WithFullStop>
                </p>
            </Example>
        </>
    );
}

export function ColorExamples() {
    return colorGroups.map((group) => (
        <Example key={group.title} title={group.title}>
            <ul className="grid grid-cols-2 gap-x-4 gap-y-3 sm:grid-cols-3">
                {group.colors.map((color) => (
                    <li
                        key={color}
                        className="flex min-w-0 items-center gap-2.5"
                    >
                        <span
                            className={`size-8 shrink-0 rounded-md border ${color}`}
                        />
                        <span className="min-w-0 text-sm wrap-break-word">
                            {color.replace("bg-", "")}
                        </span>
                    </li>
                ))}
            </ul>
        </Example>
    ));
}

export function TypeExamples() {
    return (
        <dl className="flex flex-col gap-6">
            {typeSizes.map((size) => (
                <div
                    key={size.name}
                    className="flex flex-col gap-1 md:flex-row md:items-baseline md:gap-8"
                >
                    <dt className="shrink-0 text-sm text-muted-foreground md:w-56">
                        {size.name}: {size.use}
                    </dt>
                    <dd className={`min-w-0 tracking-tight ${size.className}`}>
                        In its very place
                    </dd>
                </div>
            ))}
        </dl>
    );
}
