import Link from "next/link";
import { cn } from "cn";
import type { LucideIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";
import { CopyButton } from "@/components/ui/copy-button";
import { describeOpens, describeState, type SharedItem } from "./item-state";

type SharedItemRowProps = {
    icon: LucideIcon;
    item: SharedItem;
    /** The page of the item. A click on any place of the row opens it. */
    href: string;
    title: string;
    /** One line, such as the page that a link opens. */
    details: string;
    /** What the button copies. */
    url: string;
    /** When the list arrived, in milliseconds. */
    now: number;
};

/** One line in the list of links or texts. */
export function SharedItemRow({
    icon,
    item,
    href,
    title,
    details,
    url,
    now,
}: SharedItemRowProps) {
    const isWorking = item.status === "ACTIVE";

    return (
        <li className="relative -mx-3 flex items-start gap-4 rounded-lg px-3 py-4 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60">
            <IconBox icon={icon} tone={isWorking ? "soft" : "quiet"} />

            <div className="flex min-w-0 flex-1 flex-col gap-x-6 gap-y-1 @2xl:flex-row @2xl:justify-between">
                <div className="min-w-0">
                    <Link
                        href={href}
                        className={cn(
                            "font-semibold wrap-anywhere outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring",
                            !isWorking && "text-muted-foreground",
                        )}
                    >
                        <span className="line-clamp-2">{title}</span>
                    </Link>
                    <p className="truncate text-muted-foreground">{details}</p>
                </div>

                <p className="flex shrink-0 flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums @2xl:flex-col @2xl:items-end @2xl:text-base">
                    <span className="text-foreground">
                        {describeOpens(item)}
                    </span>
                    <span className="@2xl:text-sm">
                        {describeState(item, now)}
                    </span>
                </p>
            </div>

            {/* Keeps its place, so the numbers of all rows stay in one line. */}
            <div className="relative z-10 -my-0.5 size-11 shrink-0">
                {item.status !== "BLOCKED" && (
                    <CopyButton
                        text={url}
                        label={`Copy link ${title}`}
                        hasOnlyIcon
                        variant="ghost"
                    />
                )}
            </div>
        </li>
    );
}
