"use client";

import Link from "next/link";
import { cn } from "cn";
import { JumpLink } from "@/components/jump-link";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";
import { chapters } from "./chapters";
import { HeaderLinks } from "./header-links";
import { HomeMenu } from "./home-menu";
import { pageWidth } from "./page-width";
import { useCurrentChapter } from "./use-current-chapter";

const navLink =
    "relative flex h-18 items-center rounded-lg px-3.5 font-medium whitespace-nowrap text-muted-foreground transition-colors hover:text-foreground focus-visible:-outline-offset-8 focus-visible:outline-2 focus-visible:outline-ring aria-current:text-foreground motion-reduce:transition-none";

/** Stays at the top. A small mark shows the name of the part that the user reads now. */
export function HomeHeader({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    const currentChapter = useCurrentChapter();

    return (
        <header className="sticky top-0 z-30 bg-sky">
            <div
                className={cn(
                    pageWidth,
                    "flex h-16 items-center gap-2 max-sm:pr-3 lg:h-18",
                )}
            >
                <Link
                    href="/"
                    className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring max-xl:mr-auto"
                >
                    <Logo className="h-7 w-auto lg:h-8" />
                </Link>

                <nav aria-label="Main" className="mx-auto hidden xl:block">
                    <ul className="flex">
                        {chapters.map(({ id, label }) => (
                            <li key={id}>
                                <JumpLink
                                    to={id}
                                    aria-current={
                                        id === currentChapter
                                            ? "true"
                                            : undefined
                                    }
                                    className={cn(
                                        navLink,
                                        "after:absolute after:inset-x-3.5 after:bottom-0 after:h-1 after:scale-x-0 after:rounded-t-full after:bg-primary after:transition-[scale] after:duration-500 after:ease-settle aria-current:after:scale-x-100 motion-reduce:after:transition-none",
                                    )}
                                >
                                    {label}
                                </JumpLink>
                            </li>
                        ))}
                        <li>
                            {/* Loading it in advance would make this page slower for everybody. */}
                            <Link
                                href="/discover"
                                prefetch={false}
                                className={navLink}
                            >
                                Discover
                            </Link>
                        </li>
                        <li>
                            <Link
                                href="/download"
                                prefetch={false}
                                className={navLink}
                            >
                                Download
                            </Link>
                        </li>
                    </ul>
                </nav>

                <ThemeToggle />

                <HeaderLinks isLoggedIn={isLoggedIn} />
                <HomeMenu isLoggedIn={isLoggedIn} />
            </div>
        </header>
    );
}
