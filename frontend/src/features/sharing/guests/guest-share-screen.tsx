"use client";

import Link from "next/link";
import { Logo } from "@/components/logo";
import { MainHeading } from "@/components/main-heading";
import { ThemeToggle } from "@/components/theme-toggle";
import { ButtonLink } from "@/components/ui/button-link";
import { AccountExtras } from "./account-extras";
import { GuestComposer } from "./guest-composer";
import { GuestItemList } from "./guest-item-list";

const pageWidth = "mx-auto w-full max-w-6xl px-5 sm:px-8";

/** The page for sharing without an account. */
export function GuestShareScreen({ isOn }: { isOn: boolean }) {
    return (
        <>
            <header
                className={`${pageWidth} flex h-16 items-center gap-2 lg:h-18`}
            >
                <Link
                    href="/"
                    className="mr-auto flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <Logo className="h-7 w-auto lg:h-8" />
                </Link>

                <ThemeToggle />
                <ButtonLink href="/login" variant="ghost">
                    Log in
                </ButtonLink>
            </header>

            <main
                className={`${pageWidth} grid gap-x-14 gap-y-14 pt-8 pb-20 lg:grid-cols-[minmax(0,1fr)_23rem] lg:pt-14`}
            >
                <div className="flex min-w-0 flex-col gap-12">
                    <div>
                        <MainHeading className="text-5xl">
                            {isOn
                                ? "Share something now"
                                : "Sharing needs an account"}
                        </MainHeading>

                        <p className="mt-4 max-w-prose text-lg text-pretty text-muted-foreground">
                            {isOn
                                ? "Paste a long address and get a short one. Or write a text and send its link. You need no account."
                                : "Right now, only people with an account can share. It is free, and you can start in a minute."}
                        </p>

                        <div className="mt-8">
                            {isOn ? (
                                <GuestComposer label="What do you want to share?" />
                            ) : (
                                <ButtonLink href="/signup" size="lg">
                                    Create a free account
                                </ButtonLink>
                            )}
                        </div>
                    </div>

                    <GuestItemList />
                </div>

                <div>
                    <AccountExtras />
                </div>
            </main>
        </>
    );
}
