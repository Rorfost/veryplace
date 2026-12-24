"use client";

import Link from "next/link";
import { cn } from "cn";
import { Logo, LogoSymbol } from "@/components/logo";
import { menuPages, useCurrentMark } from "./menu-pages";
import { UserMenu } from "./user-menu";

const menuLink = cn(
    "group relative flex items-center rounded-lg text-muted-foreground transition-colors hover:text-foreground aria-current:text-foreground motion-reduce:transition-none",
    "focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring",
    // Tablet
    "max-lg:min-h-15.5 max-lg:flex-col max-lg:justify-center max-lg:gap-1 max-lg:text-sm max-lg:font-medium max-lg:hover:bg-muted max-lg:aria-current:bg-muted max-lg:aria-current:font-semibold",
    // Desktop
    "lg:min-h-11 lg:px-3 lg:font-display lg:text-xl lg:font-bold lg:tracking-tight",
);

const menuBall = cn(
    "absolute -translate-y-4 scale-0 rounded-full bg-highlight group-aria-current:translate-y-0 group-aria-current:scale-100",
    // Only the ball of the new page moves.
    "group-aria-current:transition-[translate,scale] group-aria-current:duration-600 group-aria-current:ease-drop motion-reduce:transition-none",
    // Tablet: on the line of the menu
    "max-lg:top-1/2 max-lg:-right-3.25 max-lg:-mt-1.25 max-lg:size-2.5",
    // Desktop: the full stop after the word
    "lg:bottom-[0.3em] lg:left-full lg:ml-0.75 lg:size-1.5",
);

/** On a desktop with words only. On a tablet it is narrow, with an icon above each word. */
export function SideMenu() {
    const currentMark = useCurrentMark();

    return (
        <div className="sticky top-0 z-10 hidden h-dvh flex-col border-r md:flex">
            <div className="flex h-19 shrink-0 items-center max-lg:justify-center lg:px-6">
                <Link
                    href="/dashboard"
                    className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <LogoSymbol className="h-7.5 w-auto lg:hidden" />
                    <Logo className="h-6.5 w-auto max-lg:hidden" />
                </Link>
            </div>

            <nav
                aria-label="Main"
                // On a tablet it is a little wider than the menu, so it does not cut off the ball.
                className="flex-1 overflow-y-auto px-2 py-1 max-lg:-mr-2 max-lg:pr-4 lg:px-3"
            >
                <ul className="flex flex-col gap-0.5">
                    {menuPages.map((page) => (
                        <li key={page.address}>
                            <Link
                                href={page.address}
                                aria-current={currentMark(page)}
                                className={menuLink}
                            >
                                <page.icon
                                    aria-hidden="true"
                                    className="size-5 lg:hidden"
                                />

                                <span className="lg:relative">
                                    {page.name}
                                    <span
                                        aria-hidden="true"
                                        className={menuBall}
                                    />
                                </span>
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            <UserMenu />
        </div>
    );
}
