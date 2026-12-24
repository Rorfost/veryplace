import { Logo } from "@/components/logo";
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
        name: "text-6xl",
        use: "Home page, desktop",
        className: "font-display text-6xl font-bold",
    },
    {
        name: "text-5xl",
        use: "Home page, tablet",
        className: "font-display text-5xl font-bold",
    },
    {
        name: "text-4xl",
        use: "Home page, phone",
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
    return <Logo className="h-9 w-auto max-w-full" />;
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
