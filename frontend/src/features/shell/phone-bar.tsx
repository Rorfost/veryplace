"use client";

import Link from "next/link";
import { menuPages, useCurrentMark } from "./menu-pages";
import { phoneBarItem } from "./phone-bar-item";
import { PhoneMenu } from "./phone-menu";

/** The first pages of the menu. Together with "Menu", more do not fit on a small phone. */
const LINKS_IN_THE_BAR = 4;

/** At the bottom of a phone, where the thumb is. */
export function PhoneBar() {
    const currentMark = useCurrentMark();

    return (
        <nav
            aria-label="Main"
            data-field="brand"
            className="fixed inset-x-0 bottom-0 z-30 flex h-16 md:hidden"
        >
            {menuPages.slice(0, LINKS_IN_THE_BAR).map((page) => (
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

            <PhoneMenu />
        </nav>
    );
}
