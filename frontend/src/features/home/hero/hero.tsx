import { cn } from "cn";
import { Fan } from "@/components/fan";
import { ButtonLink } from "@/components/ui/button-link";
import { pageWidth } from "../page-width";
import { AppWindow } from "./app-window";

export function Hero() {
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
                            The very place for your notes, tasks, links and
                            files.
                        </h1>

                        <p className="mt-6 max-w-[34em] text-lg text-pretty text-muted-foreground">
                            Save a thing in seconds, find it with one search,
                            and share it on your own terms. All in one calm
                            place.
                        </p>

                        <div className="mt-8 flex flex-wrap items-center gap-x-6 gap-y-4">
                            <ButtonLink
                                href="/signup"
                                size="lg"
                                className="max-sm:w-full"
                            >
                                Get started
                            </ButtonLink>
                            <p className="text-muted-foreground">
                                Or try it below first. You need no account.
                            </p>
                        </div>
                    </div>

                    {/* The preview covers the point that holds the leaves, so they come out of it. */}
                    <Fan className="mx-auto mt-12 self-end [--leaf:min(20vw,6.5rem)] lg:mb-10 lg:[--leaf:clamp(6rem,9.5vw,9.5rem)]" />
                </div>
            </div>

            <div className={cn(pageWidth, "relative -mt-18 lg:-mt-26")}>
                <AppWindow />
            </div>
        </section>
    );
}
