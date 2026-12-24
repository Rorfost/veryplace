"use client";

import { Suspense, use } from "react";
import { ButtonLink } from "@/components/ui/button-link";

/** The buttons on the right of the header. Small screens have them in the menu. */
export function HeaderLinks({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    return (
        <div className="hidden gap-1.5 sm:flex">
            {/* Keeps the space empty for a moment, so the wrong buttons never show. */}
            <Suspense
                fallback={
                    <div className="invisible contents">
                        <VisitorLinks />
                    </div>
                }
            >
                <RightLinks isLoggedIn={isLoggedIn} />
            </Suspense>
        </div>
    );
}

function RightLinks({ isLoggedIn }: { isLoggedIn: Promise<boolean> }) {
    return use(isLoggedIn) ? (
        <ButtonLink href="/dashboard">Open VeryPlace</ButtonLink>
    ) : (
        <VisitorLinks />
    );
}

function VisitorLinks() {
    return (
        <>
            <ButtonLink href="/login" variant="ghost">
                Log in
            </ButtonLink>
            <ButtonLink href="/signup">Create your account</ButtonLink>
        </>
    );
}
