"use client";

import Link from "next/link";
import { menuPages, useCurrentMark } from "./menu-pages";
import { phoneBarItem } from "./phone-bar-item";
import { PhoneMenu } from "./phone-menu";

/** The first pages of the menu. Together with "Menu", more do not fit on a small phone. */
const LINKS_IN_THE_BAR = 4;

/** At the bottom of a phone, where the thumb is. The ball lies on its edge above the open page. */
export function PhoneBar() {
    const currentMark = useCurrentMark();

    return (
        <nav
            aria-label="Main"
            className="fixed inset-x-0 bottom-0 z-30 flex h-16 border-t bg-card md:hidden"
        >
            {menuPages.slice(0, LINKS_IN_THE_BAR).map((page) => (
                <Link
                    key={page.address}
                    href={page.address}
                    aria-current={currentMark(page)}
                    className={phoneBarItem}
                >
                    <span
                        aria-hidden="true"
                        className="absolute -top-2.5 left-1/2 size-2.5 -translate-x-1/2 -translate-y-5 scale-0 rounded-full bg-highlight group-aria-current:translate-y-0 group-aria-current:scale-100 group-aria-current:transition-[translate,scale] group-aria-current:duration-600 group-aria-current:ease-drop motion-reduce:transition-none"
                    />
                    <page.icon aria-hidden="true" className="size-5" />
                    {page.name}
                </Link>
            ))}

            <PhoneMenu />
        </nav>
    );
}
