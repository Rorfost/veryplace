import { RowLink } from "@/components/row-link";

type DashboardRowProps = {
    /** The page of the item, or the website of a bookmark. */
    href: string;
    isWebsite?: boolean;
    title: string;
    /** One line below the title. */
    details: React.ReactNode;
    /** On the right, such as a day or a number. */
    side: string;
    /** One button with only an icon. */
    action?: React.ReactNode;
};

/** One item on the dashboard. A click on any place of the row opens it. */
export function DashboardRow({
    href,
    isWebsite,
    title,
    details,
    side,
    action,
}: DashboardRowProps) {
    return (
        <li className="relative -mx-3 flex items-center gap-3 rounded-lg px-3 py-2.5 transition-colors duration-150 hover:bg-muted/60 motion-reduce:transition-none">
            <div className="min-w-0 flex-1">
                <div className="flex items-baseline gap-4">
                    <div className="min-w-0 flex-1">
                        <RowLink href={href} isWebsite={isWebsite}>
                            <span dir="auto" className="block truncate">
                                {title}
                            </span>
                        </RowLink>
                    </div>
                    <p className="shrink-0 text-sm text-muted-foreground tabular-nums">
                        {side}
                    </p>
                </div>

                {/* The line has a height without a text too, so all rows look the same. */}
                <p
                    dir="auto"
                    className="min-h-5 truncate text-sm text-muted-foreground"
                >
                    {details}
                </p>
            </div>

            {action && <div className="relative z-10 -mr-2">{action}</div>}
        </li>
    );
}
