"use client";

import {
    ChevronsUpDownIcon,
    LogOutIcon,
    MessageSquareIcon,
    MoonIcon,
    SunIcon,
} from "lucide-react";
import {
    Menu,
    MenuContent,
    MenuItem,
    MenuLinkItem,
    MenuSeparator,
    MenuSwitchItem,
    MenuTrigger,
} from "@/components/ui/menu";
import { Spinner } from "@/components/ui/spinner";
import { UserTile } from "@/components/user-tile";
import { useLogOut } from "@/features/account/session/log-out";
import { useAccount } from "@/features/account/session/login-watcher";
import { useOpenFeedback } from "@/features/feedback/feedback-provider";
import { chooseTheme, useTheme } from "@/lib/theme";
import { useCurrentMark, useUserPages } from "./menu-pages";

/** At the bottom of the side menu. A tablet has only space for the tile. */
export function UserMenu() {
    const { name, email, photoUrl } = useAccount();
    const { logOut, isLeaving } = useLogOut();
    const isDark = useTheme() === "dark";
    const openFeedback = useOpenFeedback();
    const userPages = useUserPages();
    const currentMark = useCurrentMark();
    const isCurrent = userPages.some((page) => currentMark(page));

    return (
        <Menu>
            <MenuTrigger
                data-current={isCurrent ? "" : undefined}
                className="m-2 flex cursor-pointer items-center gap-3 rounded-lg p-2 text-left transition-colors hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring aria-expanded:bg-muted data-current:bg-muted max-lg:justify-center motion-reduce:transition-none lg:mx-3"
            >
                <span className="sr-only">Your account:</span>{" "}
                <UserTile
                    name={name}
                    photoUrl={photoUrl}
                    className="bg-leaf-3 text-leaf-3-foreground"
                />
                <span className="min-w-0 flex-1 leading-snug max-lg:sr-only">
                    <span className="block truncate font-semibold">{name}</span>{" "}
                    <span className="block truncate text-sm text-muted-foreground">
                        {email}
                    </span>
                </span>
                <ChevronsUpDownIcon
                    aria-hidden="true"
                    className="size-5 shrink-0 text-muted-foreground max-lg:hidden"
                />
            </MenuTrigger>

            <MenuContent side="top">
                {/* In full, because the button cuts long ones off. */}
                <div className="max-w-80 px-3 py-2 leading-snug wrap-anywhere">
                    <p className="font-semibold">{name}</p>
                    <p className="text-sm text-muted-foreground">{email}</p>
                </div>

                {userPages.map((page) => (
                    <MenuLinkItem
                        key={page.address}
                        href={page.address}
                        prefetch={page.prefetch}
                        aria-current={currentMark(page)}
                    >
                        <page.icon />
                        {page.name}
                    </MenuLinkItem>
                ))}

                <MenuSwitchItem
                    checked={isDark}
                    onCheckedChange={(isOn) =>
                        chooseTheme(isOn ? "dark" : "light")
                    }
                >
                    {isDark ? <MoonIcon /> : <SunIcon />}
                    Dark theme
                </MenuSwitchItem>

                <MenuItem onClick={openFeedback}>
                    <MessageSquareIcon />
                    Send feedback
                </MenuItem>

                <MenuSeparator />

                <MenuItem
                    closeOnClick={false}
                    aria-busy={isLeaving}
                    onClick={logOut}
                >
                    {isLeaving ? <Spinner /> : <LogOutIcon />}
                    Log out
                </MenuItem>
            </MenuContent>
        </Menu>
    );
}
