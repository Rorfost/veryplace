"use client";

import { useEffect } from "react";
import { OpeningLogo } from "@/components/opening-logo";

const START_PAGE = "/dashboard";

/**
 * The installed app starts here. The first private page shows nothing until the server knows the user,
 * so without this page the screen would be empty for that time. The browser keeps this page, and the
 * logo moves, until the next one is ready.
 *
 * It looks like the start screen that the phone draws from "manifest.ts", so both look like one.
 */
export function OpeningApp() {
    useEffect(() => {
        // Not the router, because it would show an empty page in between. The Back button skips this page.
        window.location.replace(START_PAGE);
    }, []);

    return (
        <main className="dark fixed inset-0 z-50 grid place-items-center bg-(--vp-navy) text-foreground">
            <OpeningLogo className="h-24" label="Opening VeryPlace…" />

            {/* Comes only when the start takes long. */}
            <p className="absolute inset-x-5 bottom-[max(3rem,env(safe-area-inset-bottom))] animate-appear text-center [animation-delay:5s]">
                Almost there…
            </p>
        </main>
    );
}
