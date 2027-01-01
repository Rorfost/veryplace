"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "cn";
import {
    LogOutIcon,
    MenuIcon,
    MessageSquareIcon,
    MoonIcon,
    SunIcon,
} from "lucide-react";
import { FullScreenMenu, largeMenuWord } from "@/components/full-screen-menu";
import { Spinner } from "@/components/ui/spinner";
import { SwitchMark } from "@/components/ui/switch-mark";
import { UserTile } from "@/components/user-tile";
import { useLogOut } from "@/features/account/session/log-out";
import { useAccount } from "@/features/account/session/login-watcher";
import { useOpenFeedback } from "@/features/feedback/feedback-provider";
import { chooseTheme, useTheme } from "@/lib/theme";
import {
    trashPage,
    useCurrentMark,
    useMenuPages,
    useUserPages,
} from "./menu-pages";
import { News } from "./news";
import { phoneBarItem } from "./phone-bar-item";

const row =
    "flex min-h-12 w-full cursor-pointer items-center gap-3 rounded-lg px-3 text-left font-medium focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring [&>svg]:size-5";

/** Everything that is not in the bar of a phone: all pages, the theme, feedback and the logout. */
export function PhoneMenu() {
    const pathname = usePathname();
    const currentMark = useCurrentMark();
    const menuPages = useMenuPages();
    const hasNews = menuPages.some(({ news = 0 }) => news > 0);

    // The page where the user opened the menu. It closes with this page, for example when the user
    // goes back in the browser.
    const [openOn, setOpenOn] = useState<string>();
    const close = () => setOpenOn(undefined);

    if (openOn && openOn !== pathname) {
        close();
    }

    return (
        <FullScreenMenu
            isOpen={openOn === pathname}
            onOpenChange={(isOpen) => setOpenOn(isOpen ? pathname : undefined)}
            from="bottom"
            trigger={
                <button className={phoneBarItem}>
                    <MenuIcon aria-hidden="true" className="size-5" />
                    Menu
                    {hasNews && (
                        <span className="absolute top-2.5 left-1/2 ml-2.5 size-2.5 rounded-full bg-mark">
                            <span className="sr-only">Something is new</span>
                        </span>
                    )}
                </button>
            }
        >
            <nav aria-label="All pages" className="my-auto py-6">
                <ul>
                    {menuPages.map((page) => (
                        <li key={page.address}>
                            <Link
                                href={page.address}
                                onClick={close}
                                aria-current={currentMark(page)}
                                className={cn(
                                    largeMenuWord,
                                    "text-[clamp(2.25rem,min(12vw,8.2svh),4rem)] text-muted-foreground aria-current:text-foreground",
                                )}
                            >
                                {page.name}
                                <News
                                    count={page.news}
                                    className="ml-3 inline-grid align-middle"
                                />
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            <UserRows onLeave={close} />
        </FullScreenMenu>
    );
}

/** "onLeave" closes the menu. */
function UserRows({ onLeave }: { onLeave: () => void }) {
    const { name, email, photoUrl } = useAccount();
    const { logOut, isLeaving } = useLogOut();
    const isDark = useTheme() === "dark";
    const openFeedback = useOpenFeedback();
    const userPages = useUserPages();
    const currentMark = useCurrentMark();

    return (
        <div className="-mx-3 border-t pt-3.5">
            <div className="flex min-h-14 items-center gap-3 px-3">
                <UserTile
                    name={name}
                    photoUrl={photoUrl}
                    className="bg-leaf-3 text-leaf-3-foreground"
                />
                <div className="min-w-0 leading-snug wrap-anywhere">
                    <p className="font-semibold">{name}</p>
                    <p className="text-sm">{email}</p>
                </div>
            </div>

            {[trashPage, ...userPages].map((page) => (
                <Link
                    key={page.address}
                    href={page.address}
                    prefetch={page.prefetch}
                    onClick={onLeave}
                    aria-current={currentMark(page)}
                    className={cn(row, "aria-current:bg-muted")}
                >
                    <page.icon aria-hidden="true" />
                    {page.name}
                </Link>
            ))}

            <button
                role="switch"
                aria-checked={isDark}
                onClick={() => chooseTheme(isDark ? "light" : "dark")}
                className={row}
            >
                {isDark ? (
                    <MoonIcon aria-hidden="true" />
                ) : (
                    <SunIcon aria-hidden="true" />
                )}
                <span className="flex-1">Dark theme</span>
                <SwitchMark isOn={isDark} />
            </button>

            <button
                onClick={() => {
                    onLeave();
                    openFeedback();
                }}
                className={row}
            >
                <MessageSquareIcon aria-hidden="true" />
                Send feedback
            </button>

            <button aria-busy={isLeaving} onClick={logOut} className={row}>
                {isLeaving ? <Spinner /> : <LogOutIcon aria-hidden="true" />}
                Log out
            </button>
        </div>
    );
}
