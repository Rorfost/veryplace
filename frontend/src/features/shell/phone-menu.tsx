"use client";

import Link from "next/link";
import { LayoutGridIcon } from "lucide-react";
import { PhoneSheet } from "@/components/phone-sheet";
import { trashPage, useCurrentMark, useMenuPages } from "./menu-pages";
import { News } from "./news";
import { phoneBarItem } from "./phone-bar-item";
import { useOpenOnPage } from "./use-open-on-page";

/** All pages, also the ones without a place in the bar of a phone. The account has its own sheet. */
export function PhoneMenu() {
    const currentMark = useCurrentMark();
    const menuPages = useMenuPages();
    const { isOpen, setIsOpen } = useOpenOnPage();
    const hasNews = menuPages.some(({ news = 0 }) => news > 0);

    return (
        <PhoneSheet
            title="Menu"
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <button className={phoneBarItem}>
                    <LayoutGridIcon aria-hidden="true" className="size-5" />
                    Menu
                    {hasNews && (
                        <span className="absolute top-2.5 left-1/2 ml-2.5 size-2.5 rounded-full bg-mark">
                            <span className="sr-only">Something is new</span>
                        </span>
                    )}
                </button>
            }
        >
            <nav aria-label="All pages" className="pt-2">
                <ul className="grid grid-cols-3 gap-2">
                    {[...menuPages, trashPage].map((page) => (
                        <li key={page.address}>
                            <Link
                                href={page.address}
                                onClick={() => setIsOpen(false)}
                                aria-current={currentMark(page)}
                                className="relative flex min-h-21 flex-col items-center justify-center gap-2 rounded-xl bg-muted px-1 text-center font-medium transition-colors focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring active:bg-accent aria-current:bg-leaf-4 aria-current:text-leaf-4-foreground motion-reduce:transition-none"
                            >
                                <page.icon
                                    aria-hidden="true"
                                    className="size-5.5"
                                />
                                {page.name}
                                <News
                                    count={page.news}
                                    className="absolute top-2 right-2"
                                />
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>
        </PhoneSheet>
    );
}
