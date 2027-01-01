"use client";

import Link from "next/link";
import { cn } from "cn";
import { Logo, LogoSymbol } from "@/components/logo";
import { type MenuPage, useCurrentMark } from "./menu-pages";
import { News } from "./news";

/** A link or a button in this menu, always with an icon in front. */
export const sideMenuItem = cn(
    "relative flex w-full cursor-pointer items-center rounded-lg font-medium text-muted-foreground transition-colors not-aria-current:hover:bg-muted not-aria-current:hover:text-foreground aria-current:bg-leaf-4 aria-current:text-leaf-4-foreground motion-reduce:transition-none",
    "focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring",
    // Tablet
    "max-lg:min-h-15.5 max-lg:flex-col max-lg:justify-center max-lg:gap-1 max-lg:text-sm",
    // Desktop
    "lg:min-h-control lg:gap-3 lg:px-3",
);

type SideMenuProps = {
    /** Where the logo leads. */
    startPage: string;
    /** For a part of VeryPlace with its own menu, such as "Admin area". */
    title?: string;
    /** Above the pages. */
    search?: React.ReactNode;
    pages: MenuPage[];
    /** Below the pages, at the bottom. */
    children: React.ReactNode;
};

/** On a desktop with icons and words. On a tablet it is narrow, with an icon above each word. */
export function SideMenu({
    startPage,
    title,
    search,
    pages,
    children,
}: SideMenuProps) {
    const currentMark = useCurrentMark();

    return (
        <div
            data-field="brand"
            className="sticky top-0 z-10 hidden h-dvh flex-col md:flex"
        >
            <div className="flex h-16 shrink-0 items-center max-lg:justify-center lg:px-6">
                <Link
                    href={startPage}
                    className="flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <LogoSymbol className="h-6 w-auto lg:hidden" />
                    <Logo className="h-6.5 w-auto max-lg:hidden" />
                </Link>
            </div>

            <nav
                aria-label="Main"
                className="flex-1 overflow-y-auto px-2 py-1 lg:px-3"
            >
                {title && (
                    <p className="px-3 pb-3 font-medium text-muted-foreground max-lg:hidden">
                        {title}
                    </p>
                )}

                {search}

                <ul className="flex flex-col gap-0.5">
                    {pages.map((page) => (
                        <li key={page.address}>
                            <Link
                                href={page.address}
                                aria-current={currentMark(page)}
                                className={sideMenuItem}
                            >
                                <page.icon
                                    aria-hidden="true"
                                    className="size-5 lg:size-4.5"
                                />
                                {page.name}
                                <News
                                    count={page.news}
                                    // On a tablet, there is no space next to the word.
                                    className="max-lg:absolute max-lg:top-1 max-lg:right-1 max-lg:h-5 max-lg:min-w-5 lg:ml-auto"
                                />
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            {children}
        </div>
    );
}
