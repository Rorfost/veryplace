import { cn } from "cn";

type ChapterHeadingProps = {
    title: string;
    className?: string;
    children: React.ReactNode;
};

export function ChapterHeading({
    title,
    className,
    children,
}: ChapterHeadingProps) {
    return (
        <div className={className}>
            <h2 className="font-display text-5xl font-bold tracking-tight text-balance">
                {title}
            </h2>
            <p className="mt-5 max-w-[33em] text-lg text-pretty text-muted-foreground">
                {children}
            </p>
        </div>
    );
}

type ChapterProps = Omit<React.ComponentProps<"section">, "id"> & {
    id: string;
};

/** The space around one part. The header covers the top of the screen, so a link stops below it. */
export function Chapter({ className, ...props }: ChapterProps) {
    return (
        <section
            className={cn("scroll-mt-16 py-20 lg:py-28", className)}
            {...props}
        />
    );
}
