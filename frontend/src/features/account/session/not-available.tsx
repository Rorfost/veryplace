"use client";

import { WithFullStop } from "@/components/full-stop";
import { Logo } from "@/components/logo";
import { Tile } from "@/components/tile";
import { Button } from "@/components/ui/button";
import { reloadPage } from "@/lib/fresh-page";

/** In place of a private page while the backend does not answer. The user may still be logged in. */
export function NotAvailable() {
    return (
        <main className="flex flex-1 flex-col">
            <div className="px-5 py-4.5 sm:px-6 lg:px-10">
                <Logo className="h-6.5 w-auto" />
            </div>

            <div className="my-auto flex flex-col items-start gap-6 px-5 pb-16 sm:px-6 lg:px-10">
                <Tile drawing="symbol" color="cobalt" className="size-28" />

                <h1 className="max-w-[12em] font-display text-[clamp(2.5rem,7vw,5rem)] leading-[0.95] font-bold tracking-[-0.04em]">
                    <WithFullStop>VeryPlace is not available</WithFullStop>
                </h1>

                <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                    We cannot open your page right now. Your things are safe.
                    Try again in a few minutes.
                </p>

                <Button size="lg" onClick={reloadPage}>
                    Try again
                </Button>
            </div>
        </main>
    );
}
