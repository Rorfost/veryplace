import { WithFullStop } from "@/components/full-stop";
import { Tile, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";
import { ButtonLink } from "@/components/ui/button-link";
import { Reveal } from "./reveal";

/** The first 4 show on phones, the first 6 on tablets and all of them on large screens. */
const tiles: { drawing: TileName; color: BlockColor }[] = [
    { drawing: "note", color: "cobalt" },
    { drawing: "link", color: "ink" },
    { drawing: "task", color: "sky" },
    { drawing: "file", color: "cobalt" },
    { drawing: "eye", color: "mist" },
    { drawing: "bookmark", color: "ink" },
    { drawing: "search", color: "cobalt" },
    { drawing: "lock", color: "sky" },
    { drawing: "code", color: "ink" },
    { drawing: "mail", color: "cobalt" },
    { drawing: "arrow", color: "mist" },
    { drawing: "symbol", color: "ink" },
];

export function ClosingSection() {
    return (
        <>
            <section data-block="coral">
                <Reveal className="grid gap-[clamp(1.75rem,3.4cqw,3.5rem)] px-5 pt-[clamp(4.5rem,9cqw,9.375rem)] pb-[clamp(3rem,6cqw,6.25rem)] sm:px-6 lg:px-10">
                    <h2 className="font-display text-[clamp(2.5rem,19cqw,7.625rem)] leading-[0.88] font-bold tracking-[-0.045em] sm:text-[clamp(3.75rem,12.2cqw,14.75rem)]">
                        Start with
                        <br />
                        <WithFullStop ballClassName="reveal-drop">
                            one thing
                        </WithFullStop>
                    </h2>

                    <div className="flex flex-wrap items-center gap-x-9 gap-y-5">
                        <ButtonLink
                            href="/signup"
                            size="lg"
                            className="bg-(--vp-midnight) text-(--vp-cloud) not-data-disabled:hover:bg-brand max-sm:w-full"
                        >
                            Create your account
                        </ButtonLink>
                        <p className="text-[clamp(1.125rem,1.7cqw,1.625rem)]">
                            A note, a link, a file. The rest will follow.
                        </p>
                    </div>
                </Reveal>
            </section>

            <div
                aria-hidden="true"
                className="grid auto-rows-[25cqw] grid-cols-4 sm:auto-rows-[16.667cqw] sm:grid-cols-6 lg:auto-rows-[8.333cqw] lg:grid-cols-12"
            >
                {tiles.map((tile, index) => (
                    <Tile
                        key={tile.drawing}
                        {...tile}
                        className={smallScreenClasses(index)}
                    />
                ))}
            </div>
        </>
    );
}

function smallScreenClasses(index: number) {
    if (index < 4) {
        return undefined;
    }

    return index < 6 ? "hidden sm:grid" : "hidden lg:grid";
}
