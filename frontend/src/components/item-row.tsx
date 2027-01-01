import Link from "next/link";
import { cn } from "cn";
import type { LucideIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";

type ItemRowProps = {
    icon: LucideIcon;
    /** In place of the icon, such as the photo of a user. */
    picture?: React.ReactNode;
    /** For something that does not work anymore. */
    isQuiet?: boolean;
    /** The page of the item. A click on any place of the row opens it. */
    href: string;
    title: string;
    /** One word next to the title, such as "Public". */
    mark?: string;
    /** One line below the title. */
    details: string;
    /** On the right, such as a number and a date. */
    side: [first: string, second: string];
    /** One button with only an icon. "false" keeps its place empty. */
    action?: React.ReactNode;
};

/** One line in a list of things that have a page. */
export function ItemRow({
    icon,
    picture,
    isQuiet = false,
    href,
    title,
    mark,
    details,
    side: [first, second],
    action,
}: ItemRowProps) {
    return (
        <li className="relative -mx-3 flex items-start gap-3.5 rounded-lg px-3 py-3 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60">
            {picture ?? (
                <IconBox icon={icon} tone={isQuiet ? "quiet" : "soft"} />
            )}

            <div className="flex min-w-0 flex-1 flex-col gap-x-6 gap-y-1 @2xl:flex-row @2xl:justify-between">
                <div className="min-w-0">
                    <div className="flex items-start gap-2.5">
                        <Link
                            href={href}
                            className={cn(
                                "min-w-0 font-semibold wrap-anywhere outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring",
                                isQuiet && "text-muted-foreground",
                            )}
                        >
                            <span dir="auto" className="line-clamp-2">
                                {title}
                            </span>
                        </Link>
                        {mark && (
                            <span className="mt-0.5 shrink-0 rounded-md bg-soft px-1.5 text-sm font-medium text-soft-foreground">
                                {mark}
                            </span>
                        )}
                    </div>
                    <p className="truncate text-muted-foreground">{details}</p>
                </div>

                <p className="flex shrink-0 flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums @2xl:flex-col @2xl:items-end @2xl:text-base">
                    <span className="text-foreground">{first}</span>
                    <span className="@2xl:text-sm">{second}</span>
                </p>
            </div>

            {/* Also without a button, so the numbers of all rows stay in one line. */}
            {action !== undefined && (
                <div className="relative z-10 -my-0.5 size-control shrink-0">
                    {action}
                </div>
            )}
        </li>
    );
}
