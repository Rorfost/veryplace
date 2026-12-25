import Link from "next/link";
import { WithFullStop } from "@/components/full-stop";
import { Logo } from "@/components/logo";
import { MainHeading } from "@/components/main-heading";
import { ThemeToggle } from "@/components/theme-toggle";
import { Tile, type BlockColor } from "@/components/tile";
import type { TileName } from "@/components/tile-drawings";

type MessageProps = {
    drawing: TileName;
    color: BlockColor;
    title: string;
    text: string;
    /** When it takes the place of something that the user just used. */
    takesFocus?: boolean;
    /** The buttons. Say what the user can do now. */
    children: React.ReactNode;
};

/** In place of a page that we cannot show. The part around it needs the class "@container". */
export function Message({
    drawing,
    color,
    title,
    text,
    takesFocus,
    children,
}: MessageProps) {
    return (
        <div className="my-auto flex flex-col items-start gap-6">
            <Tile drawing={drawing} color={color} className="size-28" />

            <MainHeading
                takesFocus={takesFocus}
                className="max-w-[12em] text-[clamp(2.5rem,7cqw,5rem)] leading-[0.95] tracking-[-0.04em]"
            >
                <WithFullStop>{title}</WithFullStop>
            </MainHeading>

            <p className="max-w-prose text-lg wrap-anywhere text-pretty text-muted-foreground">
                {text}
            </p>

            <div className="flex flex-wrap gap-3">{children}</div>
        </div>
    );
}

/** The whole page around a Message, for places without the menu of the app. */
export function MessagePage({ children }: { children: React.ReactNode }) {
    return (
        <div className="flex flex-1 flex-col">
            <header className="flex h-15.5 items-center justify-between px-5 sm:h-17 sm:px-6 lg:px-10">
                <Link
                    href="/"
                    className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <Logo className="h-6.5 w-auto" />
                </Link>

                <ThemeToggle />
            </header>

            <main className="@container flex flex-1 flex-col px-5 pt-6 pb-16 sm:px-6 lg:px-10">
                {children}
            </main>
        </div>
    );
}
