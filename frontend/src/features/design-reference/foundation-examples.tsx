import { BookmarkIcon, FileTextIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { ItemRow } from "@/components/item-row";
import { Leaf, Shelf } from "@/components/leaf";
import { Logo, LogoSymbol } from "@/components/logo";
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
            "bg-soft",
            "bg-mark",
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
        <div className="flex flex-wrap items-center gap-8">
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
                        title="Train to Goa"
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
