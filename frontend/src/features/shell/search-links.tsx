"use client";

import { useSyncExternalStore } from "react";
import Link from "next/link";
import { cn } from "cn";
import { SearchIcon } from "lucide-react";
import { buttonVariants } from "@/components/ui/button-variants";
import { searchPage, useCurrentMark } from "./menu-pages";
import { sideMenuItem } from "./side-menu";

const noChanges = () => () => {};

const useIsMac = () =>
    useSyncExternalStore(
        noChanges,
        () => navigator.platform.startsWith("Mac"),
        () => false,
    );

/** In the side menu. On a desktop it looks like the box that it opens, and shows the shortcut. */
export function SearchLink() {
    const currentMark = useCurrentMark();
    const isMac = useIsMac();

    return (
        <Link
            href={searchPage.address}
            aria-current={currentMark(searchPage)}
            aria-keyshortcuts="Control+K Meta+K"
            className={cn(
                sideMenuItem,
                "mb-1 lg:mb-3 lg:border lg:border-input lg:bg-card lg:pr-2 lg:not-aria-current:hover:border-input-hover lg:not-aria-current:hover:bg-card lg:aria-current:border-transparent",
            )}
        >
            <SearchIcon aria-hidden="true" className="size-5" />
            {searchPage.name}
            <kbd
                aria-hidden="true"
                className="ml-auto rounded-md border px-1.5 py-0.5 font-sans text-sm font-normal max-lg:hidden"
            >
                {isMac ? "⌘ K" : "Ctrl K"}
            </kbd>
        </Link>
    );
}

/** At the top of every page on a phone. */
export function PhoneSearchLink() {
    const currentMark = useCurrentMark();

    return (
        <Link
            href={searchPage.address}
            aria-label={searchPage.name}
            aria-current={currentMark(searchPage)}
            className={cn(
                buttonVariants({ variant: "ghost", size: "icon" }),
                "-mr-2.5",
            )}
        >
            <SearchIcon aria-hidden="true" className="size-5.5" />
        </Link>
    );
}
