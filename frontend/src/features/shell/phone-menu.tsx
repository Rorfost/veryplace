"use client";

import { useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "cn";
import { LogOutIcon, MenuIcon, MoonIcon, SunIcon } from "lucide-react";
import { FullScreenMenu, largeMenuWord } from "@/components/full-screen-menu";
import { WithFullStop } from "@/components/full-stop";
import { Spinner } from "@/components/ui/spinner";
import { SwitchMark } from "@/components/ui/switch-mark";
import { UserTile } from "@/components/user-tile";
import { useLogOut } from "@/features/account/session/log-out";
import { useAccount } from "@/features/account/session/login-watcher";
import { chooseTheme, useTheme } from "@/lib/theme";
import { menuPages, useCurrentMark, userPages } from "./menu-pages";
import { phoneBarItem } from "./phone-bar-item";

const row =
    "flex min-h-12 w-full cursor-pointer items-center gap-3 rounded-lg text-left font-medium focus-visible:outline-2 [&>svg]:size-5";

/** Everything that is not in the bar of a phone: all pages, the theme and the logout. */
export function PhoneMenu() {
    const pathname = usePathname();
    const currentMark = useCurrentMark();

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
                                    "text-[clamp(2.25rem,min(12vw,8.2svh),4rem)]",
                                )}
                            >
                                <WithFullStop ballClassName="not-group-aria-current:hidden">
                                    {page.name}
                                </WithFullStop>
                            </Link>
                        </li>
                    ))}
                </ul>
            </nav>

            <UserRows onOpenPage={close} />
        </FullScreenMenu>
    );
}

function UserRows({ onOpenPage }: { onOpenPage: () => void }) {
    const { name, email } = useAccount();
    const { logOut, isLeaving } = useLogOut();
    const isDark = useTheme() === "dark";
    const currentMark = useCurrentMark();

    return (
        <div className="border-t border-current/30 pt-3.5">
            <div className="flex min-h-14 items-center gap-3">
                <UserTile name={name} />
                <div className="min-w-0 leading-snug wrap-anywhere">
                    <p className="font-semibold">{name}</p>
                    <p className="text-sm">{email}</p>
                </div>
            </div>

            {userPages.map((page) => (
                <Link
                    key={page.address}
                    href={page.address}
                    onClick={onOpenPage}
                    aria-current={currentMark(page)}
                    className={cn("group", row)}
                >
                    <page.icon aria-hidden="true" />
                    <span>
                        <WithFullStop ballClassName="ml-0.75 size-1.5 not-group-aria-current:hidden">
                            {page.name}
                        </WithFullStop>
                    </span>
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

            <button aria-busy={isLeaving} onClick={logOut} className={row}>
                {isLeaving ? <Spinner /> : <LogOutIcon aria-hidden="true" />}
                Log out
            </button>
        </div>
    );
}
