"use client";

import Link from "next/link";
import { WithFullStop } from "@/components/full-stop";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";
import { Tile } from "@/components/tile";
import { LogOutButton } from "@/features/account/session/log-out-button";
import { useAccount } from "@/features/account/session/login-watcher";

/** The first page after the login. It is simple, because there is nothing to show on it yet. */
export function DashboardScreen() {
    const { name, email } = useAccount();
    const firstName = name.split(" ")[0];

    return (
        <div className="flex flex-1 flex-col">
            <header className="flex h-15.5 items-center gap-2 px-5 sm:h-17 sm:px-6 lg:px-10">
                <Link
                    href="/"
                    className="mr-auto flex min-h-11 min-w-0 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    {/* Gets a little smaller on the smallest phones. */}
                    <Logo className="h-6.5 w-auto max-w-full" />
                </Link>

                <ThemeToggle />
                <LogOutButton />
            </header>

            <main className="@container flex flex-1 flex-col">
                <div
                    data-block="cobalt"
                    className="flex flex-1 flex-col justify-end gap-5 px-5 pt-20 pb-8 sm:px-6 lg:px-10 lg:pb-10"
                >
                    <h1 className="font-display text-[clamp(3.25rem,14cqw,11rem)] leading-[0.86] font-bold tracking-[-0.045em] wrap-anywhere">
                        <WithFullStop ballClassName="motion-safe:animate-drop motion-safe:[animation-delay:0.35s]">
                            {`Hello, ${firstName}`}
                        </WithFullStop>
                    </h1>

                    <div className="flex max-w-prose flex-col gap-1 text-lg text-pretty">
                        <p>
                            Your notes, tasks, bookmarks and files will get
                            their place here.
                        </p>
                        <p className="wrap-anywhere">Logged in as {email}</p>
                    </div>
                </div>

                <div className="grid grid-cols-4 [&>*]:h-[clamp(4.5rem,18cqw,13rem)] [&_svg]:max-w-50">
                    <Tile drawing="note" color="ink" />
                    <Tile drawing="task" color="sky" />
                    <Tile drawing="link" color="mist" />
                    <Tile drawing="file" color="ink" />
                </div>
            </main>
        </div>
    );
}
