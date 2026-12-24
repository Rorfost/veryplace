"use client";

import { useSyncExternalStore } from "react";
import Link from "next/link";
import { cn } from "cn";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";
import { ButtonLink } from "@/components/ui/button-link";
import { chapters } from "./chapters";
import { HomeMenu } from "./home-menu";
import { useCurrentChapter } from "./use-current-chapter";

/** Stays at the top. A Coral ball marks the chapter that the user reads now. */
export function HomeHeader() {
    const currentChapter = useCurrentChapter();
    const isScrolled = useSyncExternalStore(
        subscribeToScroll,
        () => window.scrollY > 20,
        () => false,
    );

    return (
        <header
            className={cn(
                "sticky top-0 z-30 flex h-15.5 items-center gap-1.5 border-b bg-background pr-3 pl-5 transition-[border-color] duration-250 motion-reduce:transition-none sm:h-17 sm:px-6 lg:px-10",
                !isScrolled && "border-transparent",
            )}
        >
            <Link
                href="/"
                className="rounded-sm focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-ring max-lg:mr-auto"
            >
                <Logo className="h-6.5 w-auto" />
            </Link>

            <nav aria-label="Main" className="mr-auto ml-9 hidden lg:block">
                <ul className="flex gap-0.5">
                    {chapters.map(({ id, label }) => (
                        <li key={id}>
                            <a
                                href={`#${id}`}
                                aria-current={
                                    id === currentChapter ? "true" : undefined
                                }
                                className="group flex min-h-11 items-center gap-1 rounded-lg px-3 font-medium text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring aria-current:text-foreground motion-reduce:transition-none"
                            >
                                {label}
                                <span
                                    aria-hidden="true"
                                    className="size-1.5 translate-y-1 scale-0 rounded-full bg-highlight transition-[scale] duration-300 ease-settle group-aria-current:scale-100 motion-reduce:transition-none"
                                />
                            </a>
                        </li>
                    ))}
                </ul>
            </nav>

            <ThemeToggle />

            <ButtonLink
                href="/login"
                variant="ghost"
                className="hidden sm:inline-flex"
            >
                Log in
            </ButtonLink>
            <ButtonLink href="/signup" className="hidden sm:inline-flex">
                Create your account
            </ButtonLink>

            <HomeMenu />
        </header>
    );
}

function subscribeToScroll(listener: () => void) {
    window.addEventListener("scroll", listener, { passive: true });

    return () => window.removeEventListener("scroll", listener);
}
