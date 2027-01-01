"use client";

import { Suspense, useState } from "react";
import { cn } from "cn";
import { Fan, type FanKind } from "@/components/fan";
import { ButtonLink } from "@/components/ui/button-link";
import type { GuestKind } from "@/features/sharing/guests/schemas";
import { pageWidth } from "../page-width";
import { AppWindow } from "./app-window";
import { ShareFromHome } from "./share-from-home";

type HeroProps = {
    isLoggedIn: Promise<boolean>;
    isGuestSharingOn: Promise<boolean>;
};

/** What the visitor writes is a thing for VeryPlace too, so its leaf comes out of the fan. */
const leafOf: Record<GuestKind, FanKind> = {
    LINK: "link",
    PLAIN: "note",
    CODE: "note",
};

export function Hero({ isLoggedIn, isGuestSharingOn }: HeroProps) {
    const [kind, setKind] = useState<GuestKind | null>(null);

    return (
        <section>
            <div className="overflow-hidden bg-sky">
                <div
                    className={cn(
                        pageWidth,
                        "grid gap-x-10 pt-10 sm:pt-14 lg:grid-cols-[minmax(0,1fr)_auto] lg:pt-16",
                    )}
                >
                    <div className="lg:pb-40">
                        <h1 className="font-display text-6xl font-bold tracking-tight text-balance">
                            Put anything together. Share it with one link.
                        </h1>

                        <p className="mt-6 max-w-[34em] text-lg text-pretty text-muted-foreground">
                            Your work, a course, a project with others. Notes,
                            files, websites and tasks about it stand in one
                            collection. Keep it to yourself, or give one link to
                            the people who need it.
                        </p>

                        <ButtonLink
                            href="/signup"
                            size="lg"
                            className="mt-8 max-sm:w-full"
                        >
                            Get started
                        </ButtonLink>

                        {/* Keeps the space, so the page does not jump for a moment. */}
                        <Suspense fallback={<div className="h-34" />}>
                            <ShareFromHome
                                isLoggedIn={isLoggedIn}
                                isGuestSharingOn={isGuestSharingOn}
                                onKindChange={setKind}
                            />
                        </Suspense>
                    </div>

                    {/* The preview covers the point that holds the leaves, so they come out of it. */}
                    <Fan
                        raised={kind ? leafOf[kind] : undefined}
                        className="mx-auto mt-12 self-end [--leaf:min(20vw,6.5rem)] lg:mb-10 lg:[--leaf:clamp(6rem,9.5vw,9.5rem)]"
                    />
                </div>
            </div>

            <div className={cn(pageWidth, "relative -mt-18 lg:-mt-26")}>
                <AppWindow />
            </div>
        </section>
    );
}
