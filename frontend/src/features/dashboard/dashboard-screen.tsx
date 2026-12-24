"use client";

import { WithFullStop } from "@/components/full-stop";
import { Tile } from "@/components/tile";
import { useAccount } from "@/features/account/session/login-watcher";

/** The first page after the login. It is simple, because there is nothing to show on it yet. */
export function DashboardScreen() {
    const firstName = useAccount().name.split(" ")[0];

    return (
        <>
            <h1 className="font-display text-[clamp(3rem,10cqw,7.5rem)] leading-[0.9] font-bold tracking-[-0.045em] wrap-anywhere">
                {/* Takes no space, so the ball never goes alone to a new line after a long name. */}
                <WithFullStop ballClassName="mr-[-0.27em] motion-safe:animate-drop motion-safe:[animation-delay:0.35s]">
                    {`Hello, ${firstName}`}
                </WithFullStop>
            </h1>

            <p className="mt-5 max-w-prose text-lg text-pretty text-muted-foreground">
                Your notes, tasks, bookmarks and files will get their place
                here.
            </p>

            {/* Reaches the edges of the page. */}
            <div className="-mx-(--page-x) mt-auto -mb-(--page-bottom) grid grid-cols-4 pt-12 [&_svg]:h-auto [&_svg]:w-[min(50%,10.5rem)] [&>*]:aspect-[1/0.72]">
                <Tile drawing="note" color="ink" />
                <Tile drawing="task" color="sky" />
                <Tile drawing="link" color="mist" />
                <Tile drawing="file" color="cobalt" />
            </div>
        </>
    );
}
