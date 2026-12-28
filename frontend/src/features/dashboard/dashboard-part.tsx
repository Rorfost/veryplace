import { Children, useId } from "react";
import Link from "next/link";
import { type ItemKind, itemIcons } from "@/components/item-kinds";

type DashboardPartProps = {
    kind: ItemKind;
    title: string;
    /** What stands here when there is no item. */
    emptyText: string;
    /** The rows. */
    children: React.ReactNode;
};

/** A few items of one kind, with a link to all of them. */
export function DashboardPart({
    kind,
    title,
    emptyText,
    children,
}: DashboardPartProps) {
    const titleId = useId();
    const Icon = itemIcons[kind];

    return (
        <section aria-labelledby={titleId} className="min-w-0">
            <div className="flex items-center gap-2.5 border-b">
                <Icon
                    aria-hidden="true"
                    className="size-5 shrink-0 text-soft-foreground"
                />
                <h2
                    id={titleId}
                    className="min-w-0 flex-1 font-display text-xl font-bold tracking-tight"
                >
                    {title}
                </h2>
                <Link
                    href={`/${kind}s`}
                    className="-mr-3 shrink-0 rounded-lg px-3 py-3 text-sm font-semibold text-muted-foreground outline-offset-[-4px] outline-ring transition-colors duration-150 hover:text-foreground focus-visible:outline-2 motion-reduce:transition-none"
                >
                    All {kind}s
                </Link>
            </div>

            {Children.count(children) > 0 ? (
                <ul className="mt-1.5">{children}</ul>
            ) : (
                <p className="mt-4 max-w-prose text-pretty text-muted-foreground">
                    {emptyText}
                </p>
            )}
        </section>
    );
}
