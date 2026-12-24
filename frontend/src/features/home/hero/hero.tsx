import { WithFullStop } from "@/components/full-stop";
import { TileDrawing, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";
import { ButtonLink } from "@/components/ui/button-link";
import { ProductWall } from "./product-wall";

export function Hero() {
    return (
        <section>
            <div className="px-5 pt-[clamp(1.75rem,5svh,3.5rem)] sm:px-6 lg:px-10">
                <h1 className="font-display text-[17.6cqw] leading-[0.95] font-bold tracking-[-0.03em] sm:text-[min(11.7cqw,23.5svh)] sm:leading-[0.94] sm:whitespace-nowrap">
                    <span className="sr-only">
                        The very place for everything.
                    </span>

                    <HeadlineRow>
                        The very{" "}
                        <SmallTiles
                            tiles={[{ drawing: "note", color: "cobalt" }]}
                        />
                        place
                    </HeadlineRow>
                    <HeadlineRow className="[animation-delay:90ms]">
                        for{" "}
                        <SmallTiles
                            tiles={[
                                { drawing: "link", color: "sky" },
                                { drawing: "task", color: "ink" },
                            ]}
                        />
                        <WithFullStop ballClassName="motion-safe:animate-drop motion-safe:[animation-delay:1s]">
                            everything
                        </WithFullStop>
                    </HeadlineRow>
                </h1>

                <div className="mt-[clamp(1.25rem,3.4svh,2.25rem)] mb-[clamp(1.75rem,4.6svh,3rem)] flex flex-col justify-between gap-x-8 gap-y-5.5 motion-safe:animate-appear motion-safe:[animation-delay:0.7s] sm:flex-row sm:items-center">
                    <p className="max-w-[31em] text-[clamp(1.125rem,1.6cqw,1.5rem)] leading-[1.4] text-balance text-muted-foreground">
                        Notes, tasks, bookmarks, files and the links you share.
                        Save them in seconds, find them from one search.
                    </p>

                    <ButtonLink href="/signup" size="lg" className="group">
                        Create your account
                        <span
                            aria-hidden="true"
                            className="-ml-1 size-2 translate-y-1.25 rounded-full bg-highlight motion-safe:group-hover:animate-hop"
                        />
                    </ButtonLink>
                </div>
            </div>

            <ProductWall />
        </section>
    );
}

/** One row of the headline. It comes up from behind its lower edge. */
function HeadlineRow({
    className,
    children,
}: {
    className?: string;
    children: React.ReactNode;
}) {
    return (
        <span
            aria-hidden="true"
            className="-mb-[0.14em] block overflow-clip pb-[0.2em]"
        >
            <span
                className={`inline-block motion-safe:animate-rise ${className ?? ""}`}
            >
                {children}
            </span>
        </span>
    );
}

type SmallTilesProps = {
    tiles: { drawing: TileName; color: BlockColor }[];
};

/** Tiles as small as the letters around them. They open one after the other. */
function SmallTiles({ tiles }: SmallTilesProps) {
    return (
        <span className="mr-[0.13em] -ml-[0.02em] inline-flex align-[-0.035em]">
            {tiles.map(({ drawing, color }, index) => (
                <span
                    key={drawing}
                    data-block={color}
                    style={{ animationDelay: `${500 + index * 100}ms` }}
                    className="size-[0.76em] motion-safe:animate-unfold"
                >
                    <TileDrawing name={drawing} />
                </span>
            ))}
        </span>
    );
}
