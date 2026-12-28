"use client";

import { LogoSymbol } from "@/components/logo";
import { useReloadOnBack } from "@/lib/use-reload-on-back";

/**
 * After a login, a new sheet comes up and becomes the next page. So the short time until that page
 * is there is not empty. It is a picture only, because the button already says what happens.
 */
export function OpeningSheet() {
    // Without this, the sheet would still cover the page when the user comes back to it.
    useReloadOnBack();

    return (
        <div
            aria-hidden="true"
            className="fixed inset-0 z-50 overflow-hidden motion-reduce:hidden"
        >
            {/* The page behind gets darker, so the edge of the new sheet is easy to see. */}
            <div className="absolute inset-0 bg-scrim transition-opacity duration-500 starting:opacity-0" />

            <div className="folded grid size-full animate-sheet-up place-items-center bg-background">
                <LogoSymbol className="h-20 w-auto animate-breathe" />
            </div>
        </div>
    );
}
