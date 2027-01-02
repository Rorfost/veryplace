"use client";

import Link from "next/link";
import { cn } from "cn";
import {
    ChevronRightIcon,
    LogOutIcon,
    MessageSquareIcon,
    MoonIcon,
    SunIcon,
} from "lucide-react";
import { PhoneSheet } from "@/components/phone-sheet";
import { Spinner } from "@/components/ui/spinner";
import { SwitchMark } from "@/components/ui/switch-mark";
import { UserTile } from "@/components/user-tile";
import { useLogOut } from "@/features/account/session/log-out";
import { useAccount } from "@/features/account/session/login-watcher";
import { useOpenFeedback } from "@/features/feedback/feedback-provider";
import { chooseTheme, useTheme } from "@/lib/theme";
import { useCurrentMark, useUserPages } from "./menu-pages";
import { useOpenOnPage } from "./use-open-on-page";

const row =
    "flex min-h-13 w-full cursor-pointer items-center gap-3.5 px-4 text-left font-medium focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring active:bg-accent aria-current:text-link [&>svg]:size-5 [&>svg]:shrink-0";

/** At the top of every page on a phone: who is logged in, the settings, the theme and the logout. */
export function PhoneAccount() {
    const { name, email, photoUrl } = useAccount();
    const { logOut, isLeaving } = useLogOut();
    const isDark = useTheme() === "dark";
    const openFeedback = useOpenFeedback();
    const userPages = useUserPages();
    const currentMark = useCurrentMark();
    const { isOpen, setIsOpen } = useOpenOnPage();

    const tile = (size: string) => (
        <UserTile
            name={name}
            photoUrl={photoUrl}
            className={cn("bg-leaf-3 text-leaf-3-foreground", size)}
        />
    );

    return (
        <PhoneSheet
            title="Account"
            isOpen={isOpen}
            onOpenChange={setIsOpen}
            trigger={
                <button
                    aria-label="Open your account"
                    className="-mr-1.5 grid size-11 cursor-pointer place-items-center rounded-full focus-visible:outline-2 focus-visible:outline-ring"
                >
                    {tile("size-8 text-sm")}
                </button>
            }
        >
            <div className="flex items-center gap-3.5 px-2 pt-1 pb-5">
                {tile("size-13 text-xl")}
                <div className="min-w-0 leading-snug wrap-anywhere">
                    <p className="text-lg font-semibold">{name}</p>
                    <p className="text-muted-foreground">{email}</p>
                </div>
            </div>

            <div className="flex flex-col gap-3">
                <Group>
                    {userPages.map((page) => (
                        <Link
                            key={page.address}
                            href={page.address}
                            prefetch={page.prefetch}
                            onClick={() => setIsOpen(false)}
                            aria-current={currentMark(page)}
                            className={row}
                        >
                            <page.icon aria-hidden="true" />
                            <span className="flex-1">{page.name}</span>
                            <ChevronRightIcon
                                aria-hidden="true"
                                className="text-muted-foreground"
                            />
                        </Link>
                    ))}
                </Group>

                <Group>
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
                            setIsOpen(false);
                            openFeedback();
                        }}
                        className={row}
                    >
                        <MessageSquareIcon aria-hidden="true" />
                        Send feedback
                    </button>
                </Group>

                <Group>
                    <button
                        aria-busy={isLeaving}
                        onClick={logOut}
                        className={row}
                    >
                        {isLeaving ? (
                            <Spinner />
                        ) : (
                            <LogOutIcon aria-hidden="true" />
                        )}
                        Log out
                    </button>
                </Group>
            </div>
        </PhoneSheet>
    );
}

/** Rows that belong together. */
function Group({ children }: { children: React.ReactNode }) {
    return (
        <div className="divide-y overflow-hidden rounded-xl bg-muted">
            {children}
        </div>
    );
}
