import { cn } from "cn";
import { Fan } from "@/components/fan";
import { ButtonLink } from "@/components/ui/button-link";
import { pageWidth } from "./page-width";
import { Reveal } from "./reveal";

export function ClosingSection() {
    return (
        <section data-field="brand" className="overflow-hidden">
            <Reveal
                className={cn(
                    pageWidth,
                    "grid items-end gap-x-10 gap-y-14 pt-20 lg:grid-cols-[minmax(0,1fr)_auto] lg:pt-28",
                )}
            >
                <div className="lg:pb-28">
                    <h2 className="font-display text-6xl font-bold tracking-tight text-balance">
                        Start with one thing.
                    </h2>

                    <p className="mt-5 text-lg text-muted-foreground">
                        A note, a link, a file. The rest will follow.
                    </p>

                    <ButtonLink
                        href="/signup"
                        size="lg"
                        className="mt-8 max-sm:w-full"
                    >
                        Get started
                    </ButtonLink>
                </div>

                <Fan className="mx-auto mb-[calc(var(--leaf)*-0.45)] [--leaf:min(22vw,7.5rem)] lg:[--leaf:clamp(7rem,11.5vw,11rem)]" />
            </Reveal>
        </section>
    );
}
