import { cn } from "cn";
import { IconBox } from "@/components/icon-box";
import { RowLink } from "@/components/row-link";

type ListRowProps = {
    icon: React.ComponentProps<typeof IconBox>["icon"];
    /** For something that does not work now. */
    isQuiet?: boolean;
    href: string;
    name: string;
    /** Next to the name, such as "New". */
    mark?: string;
    /** Short facts below the name. */
    children: React.ReactNode;
    /** On the right, such as a menu. */
    action?: React.ReactNode;
};

/** One thing in a list, with what matters about it below its name. */
export function ListRow({
    icon,
    isQuiet = false,
    href,
    name,
    mark,
    children,
    action,
}: ListRowProps) {
    return (
        <li className="relative -mx-3 flex items-start gap-4 rounded-lg px-3 py-4 transition-colors duration-150 not-last:after:absolute not-last:after:inset-x-3 not-last:after:bottom-0 not-last:after:border-b not-last:after:border-border hover:bg-muted/60 motion-reduce:transition-none">
            <IconBox icon={icon} tone={isQuiet ? "quiet" : "soft"} />

            <div className="min-w-0 flex-1">
                <div className="flex items-start gap-2.5">
                    <RowLink href={href}>
                        <span
                            dir="auto"
                            className={cn(
                                "line-clamp-2",
                                isQuiet && "text-muted-foreground",
                            )}
                        >
                            {name}
                        </span>
                    </RowLink>
                    {mark && (
                        <span className="mt-0.5 shrink-0 rounded-md bg-primary px-1.5 text-sm font-semibold text-primary-foreground">
                            {mark}
                        </span>
                    )}
                </div>

                <div className="mt-0.5 flex flex-wrap gap-x-4 text-sm text-muted-foreground tabular-nums">
                    {children}
                </div>
            </div>

            {action && (
                <div className="relative z-10 -my-0.5 -mr-2 shrink-0">
                    {action}
                </div>
            )}
        </li>
    );
}
