"use client";

import Link from "next/link";
import { type MenuPage, useCurrentMark } from "./menu-pages";
import { phoneBarItem } from "./phone-bar-item";

type PhoneBarProps = {
    pages: MenuPage[];
    /** After the pages. */
    children: React.ReactNode;
};

/** At the bottom of a phone, where the thumb is. */
export function PhoneBar({ pages, children }: PhoneBarProps) {
    const currentMark = useCurrentMark();

    return (
        <nav
            aria-label="Main"
            data-field="brand"
            className="fixed inset-x-0 bottom-0 z-30 flex h-16 md:hidden"
        >
            {pages.map((page) => (
                <Link
                    key={page.address}
                    href={page.address}
                    aria-current={currentMark(page)}
                    className={phoneBarItem}
                >
                    <page.icon aria-hidden="true" className="size-5" />
                    {page.name}
                </Link>
            ))}

            {children}
        </nav>
    );
}
