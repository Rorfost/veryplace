import Link from "next/link";
import { cn } from "cn";
import { WithFullStop } from "@/components/full-stop";
import { Logo } from "@/components/logo";
import { Tile, TileDrawing, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";

/**
 * A wall of 4 x 5 tiles that fills the height of the screen. On small screens it is a dark bar with
 * the logo, then the words, then one row with the four tiles that belong to the form.
 */
export function AuthWall({ children }: { children: React.ReactNode }) {
    return (
        <div className="@container grid grid-cols-4 lg:sticky lg:top-0 lg:h-svh lg:grid-rows-5">
            {children}
        </div>
    );
}

const tileSize =
    "order-2 h-[clamp(3.625rem,15cqw,7.5rem)] lg:order-none lg:h-auto [&>svg]:max-w-50";

/** Only a picture. Small screens have no space for it. */
export function WallTile(props: { drawing: TileName; color: BlockColor }) {
    return <Tile {...props} className={cn(tileSize, "hidden lg:grid")} />;
}

/** One of the four tiles that also show on small screens. */
export function FormTile({
    className,
    ...props
}: React.ComponentProps<typeof Tile>) {
    return <Tile {...props} className={cn(tileSize, className)} />;
}

/** The logo leads to the home page. */
export function WallLogo({ className }: { className?: string }) {
    return (
        <Link
            href="/"
            data-block="ink"
            className={cn(
                "col-span-4 flex h-15 items-center px-5 -outline-offset-4 focus-visible:outline-2 sm:px-6 lg:col-span-2 lg:h-auto lg:px-[5cqw]",
                className,
            )}
        >
            <Logo
                tone="cloud"
                className="h-6.5 w-auto lg:h-[clamp(1.5rem,4.4cqw,2.5rem)]"
            />
        </Link>
    );
}

/** The largest words on the page. The heading of the page is above the form. */
export function WallWords({
    color,
    children,
}: {
    color: BlockColor;
    children: string;
}) {
    return (
        <p
            data-block={color}
            className="order-1 col-span-4 px-5 pt-7 pb-6 font-display text-[clamp(3rem,13.5cqw,5.75rem)] leading-[0.86] font-bold tracking-[-0.045em] sm:px-6 lg:order-none lg:row-span-2 lg:flex lg:items-end lg:px-[5cqw] lg:pt-0 lg:pb-[4.6cqw] lg:text-[min(20.5cqw,17.5svh)]"
        >
            <span className="max-w-[7em]">
                <WithFullStop ballClassName="motion-safe:animate-drop motion-safe:[animation-delay:0.35s]">
                    {children}
                </WithFullStop>
            </span>
        </p>
    );
}

type PlaceProps = {
    /** Shows what belongs here. Without it, the place is really empty. */
    drawing?: TileName;
    color: BlockColor;
    isFilled: boolean;
    /** Fills the place a moment later, so that many places can follow each other. */
    delayInMilliseconds?: number;
    /** Shows this in place of the drawing when the place is filled. */
    children?: React.ReactNode;
};

/** An empty place that gets its tile when the user has filled in one part of the form. */
export function Place({
    drawing,
    color,
    isFilled,
    delayInMilliseconds = 0,
    children,
}: PlaceProps) {
    return (
        <div
            aria-hidden="true"
            className={cn(
                tileSize,
                "relative grid min-h-0 place-items-center overflow-hidden text-muted-foreground inset-ring inset-ring-border [--block:var(--vp-bg)]",
            )}
        >
            {drawing && <TileDrawing name={drawing} className="opacity-40" />}

            <div
                data-block={color}
                data-sealed={isFilled ? "" : undefined}
                style={{ transitionDelay: `${delayInMilliseconds}ms` }}
                className={cn(
                    "group/tile absolute inset-0 grid place-items-center transition-[clip-path] duration-550 ease-sweep motion-reduce:transition-none",
                    isFilled
                        ? "[clip-path:inset(0)]"
                        : "[clip-path:inset(100%_0_0_0)]",
                )}
            >
                {children ??
                    (drawing && (
                        <TileDrawing name={drawing} className="max-w-50" />
                    ))}
            </div>
        </div>
    );
}
