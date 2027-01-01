"use client";

import Link from "next/link";
import {
    ActivityIcon,
    BookOpenIcon,
    BracesIcon,
    type LucideIcon,
    PaletteIcon,
    ScanEyeIcon,
    WorkflowIcon,
    WrenchIcon,
} from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { PageHeading } from "@/components/page-heading";
import { SwitchRow } from "@/components/switch-row";
import { useAccount } from "@/features/account/session/login-watcher";
import { textLink } from "@/features/account/form-parts";
import { setXRay, useIsXRayOn } from "../x-ray/x-ray-switch";
import { SOURCE_CODE } from "./hint-page";

const places: {
    href: string;
    name: string;
    text: string;
    icon: LucideIcon;
}[] = [
    {
        href: "/developers/api",
        name: "API",
        text: "Every address with its fields, errors, a command for curl, and a button to try it.",
        icon: BracesIcon,
    },
    {
        href: "/developers/live",
        name: "Live",
        text: "How the server, the database and the storage are doing at this moment.",
        icon: ActivityIcon,
    },
    {
        href: "/developers/design",
        name: "Design",
        text: "Every color, icon, size, movement and part, light and dark. A click copies it.",
        icon: PaletteIcon,
    },
    {
        href: "/developers/tools",
        name: "Tools",
        text: "JSON, Base64, hashes, contrast, time and IDs. Everything stays in your browser.",
        icon: WrenchIcon,
    },
    {
        href: "/developers/inside",
        name: "Inside",
        text: "The way of one click to the database, the modules, and how we keep data safe.",
        icon: WorkflowIcon,
    },
];

const docs: [name: string, path: string][] = [
    ["Run VeryPlace on your computer", "docs/SETUP.md"],
    ["Architecture", "docs/ARCHITECTURE.md"],
    ["Database", "docs/DATABASE.md"],
    ["Decisions, and why we made them", "docs/DECISIONS/README.md"],
    ["Rules for our code", "docs/CODE_RULES.md"],
];

export function StartScreen() {
    const { name } = useAccount();

    return (
        <>
            <PageHeading>{`Welcome behind the scenes, ${name.split(" ")[0]}`}</PageHeading>
            <p className="mt-3 max-w-prose text-lg text-pretty text-muted-foreground">
                This is how VeryPlace is made. Look at everything, try it, and
                take ideas for your own projects. All of it is open source.
            </p>

            <XRayPart />

            <ul className="mt-7 grid gap-x-10 border-t @3xl:grid-cols-2">
                {places.map(({ href, name, text, icon }) => (
                    <li key={href} className="border-b">
                        <Link
                            href={href}
                            className="flex h-full gap-4 rounded-sm py-5 hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring"
                        >
                            <IconBox icon={icon} />
                            <span>
                                <span className="font-semibold">{name}</span>
                                <span className="block text-pretty text-muted-foreground">
                                    {text}
                                </span>
                            </span>
                        </Link>
                    </li>
                ))}
            </ul>

            <section aria-labelledby="docs" className="mt-7">
                <h2
                    id="docs"
                    className="flex items-center gap-2.5 font-display text-xl font-bold tracking-tight"
                >
                    <BookOpenIcon aria-hidden="true" className="size-5" />
                    Read more on GitHub
                </h2>
                <ul className="mt-3 flex flex-col">
                    {docs.map(([title, path]) => (
                        <li key={path}>
                            <a
                                href={`${SOURCE_CODE}/blob/main/${path}`}
                                target="_blank"
                                rel="noreferrer"
                                className={`${textLink} inline-flex min-h-10 items-center`}
                            >
                                {title}
                            </a>
                        </li>
                    ))}
                </ul>
            </section>
        </>
    );
}

function XRayPart() {
    const isOn = useIsXRayOn();

    return (
        <section
            aria-labelledby="x-ray"
            data-field="brand"
            className="mt-6 rounded-xl p-5 sm:p-5"
        >
            <h2
                id="x-ray"
                className="flex items-center gap-2.5 font-display text-2xl font-bold tracking-tight"
            >
                <ScanEyeIcon aria-hidden="true" className="size-6" />
                X-ray
            </h2>
            <p className="mt-2 mb-5 max-w-prose text-pretty">
                Turn it on and use VeryPlace like always. A small window shows
                each request that a page sends, how long it takes, and leads you
                to its guide. Only you see it, in this browser.
            </p>
            <div className="max-w-md">
                <SwitchRow
                    title="Show the requests"
                    text="On every page after the login"
                    isOn={isOn}
                    onChange={setXRay}
                />
            </div>
        </section>
    );
}
