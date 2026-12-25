import { cn } from "cn";
import { itemIcons } from "@/components/item-kinds";
import { MarkedText } from "../marked-text";
import type { SampleItem } from "../sample-data";

/** The space around a view. The notes do without it, because they have two columns. */
export function View({ children }: { children: React.ReactNode }) {
    return <div className="px-5 py-6 sm:px-8 sm:py-8">{children}</div>;
}

export function ViewTitle({
    detail,
    children,
}: {
    /** A few words about the whole list. */
    detail?: React.ReactNode;
    children: React.ReactNode;
}) {
    return (
        <div className="mb-5 flex items-baseline justify-between gap-4">
            <p className="font-display text-2xl font-bold tracking-tight">
                {children}
            </p>
            <p className="text-muted-foreground tabular-nums">{detail}</p>
        </div>
    );
}

export function ViewGroup({
    title,
    className,
    children,
}: {
    title: string;
    className?: string;
    children: React.ReactNode;
}) {
    return (
        <div className={className}>
            <p className="mb-1.5 font-semibold">{title}</p>
            <ul>{children}</ul>
        </div>
    );
}

type RowProps = {
    detail: string;
    isUrgent?: boolean;
    children: React.ReactNode;
};

export function Row({ detail, isUrgent, children }: RowProps) {
    return (
        <div className="flex min-h-12 items-center gap-3 border-t">
            {children}
            <span
                className={cn(
                    "ml-auto pl-2 text-sm whitespace-nowrap",
                    isUrgent
                        ? "font-semibold text-error"
                        : "text-muted-foreground",
                )}
            >
                {detail}
            </span>
        </div>
    );
}

export function ItemRow({
    item,
    search = "",
}: {
    item: SampleItem;
    search?: string;
}) {
    const Icon = itemIcons[item.kind];

    return (
        <li>
            <Row detail={item.detail}>
                <Icon
                    aria-hidden="true"
                    className="size-5 shrink-0 text-muted-foreground"
                />
                <span className="truncate">
                    <MarkedText text={item.title} search={search} />
                </span>
            </Row>
        </li>
    );
}
