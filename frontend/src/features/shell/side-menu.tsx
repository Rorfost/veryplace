"use client";

import Link from "next/link";
import { cn } from "cn";
import { Logo, LogoSymbol } from "@/components/logo";
import { menuPages, useCurrentMark, userPages } from "./menu-pages";
import { UserMenu } from "./user-menu";

const menuLink = cn(
    "flex items-center rounded-lg font-medium text-muted-foreground transition-colors not-aria-current:hover:bg-muted not-aria-current:hover:text-foreground aria-current:bg-leaf-4 aria-current:text-leaf-4-foreground motion-reduce:transition-none",
    "focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring",
    // Tablet
    "max-lg:min-h-15.5 max-lg:flex-col max-lg:justify-center max-lg:gap-1 max-lg:text-sm",
    // Desktop
    "lg:min-h-11 lg:gap-3 lg:px-3",
);

/** On a desktop with icons and words. On a tablet it is narrow, with an icon above each word. */
export function SideMenu() {
    const currentMark = useCurrentMark();
    const isUserPage = userPages.some((page) => currentMark(page));

    return (
        <div
            data-field="brand"
            className="sticky top-0 z-10 hidden h-dvh flex-col md:flex"
        >
            <div className="flex h-19 shrink-0 items-center max-lg:justify-center lg:px-6">
                <Link
                    href="/dashboard"
                    className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <LogoSymbol className="h-6 w-auto lg:hidden" />
                    <Logo className="h-7 w-auto max-lg:hidden" />
                </Link>
            </div>

            <nav
                aria-label="Main"
                className="flex-1 overflow-y-auto px-2 py-1 lg:px-3"
            >
                <ul className="flex flex-col gap-1">
                    {menuPages.map((page) => (
                        <li key={page.address}>
                            <Link
                                href={page.address}
                                aria-current={currentMark(page)}
                                className={menuLink}
                            >
                                <page.icon
                                    aria-hidden="true"
                                    className="size-5"
                                />
                                {page.name}
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            <UserMenu isCurrent={isUserPage} />
        </div>
    );
}
