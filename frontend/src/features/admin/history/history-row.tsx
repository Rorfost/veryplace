import type { LucideIcon } from "lucide-react";
import { IconBox } from "@/components/icon-box";

type HistoryRowProps = {
    icon: LucideIcon;
    title: React.ReactNode;
    /** More about it, such as the reason. */
    children?: React.ReactNode;
    /** Such as "raj, today at 14:05". */
    footer: string;
};

/** One line in a list of things that happened. */
export function HistoryRow({ icon, title, children, footer }: HistoryRowProps) {
    return (
        <li className="flex gap-4 py-3 not-last:border-b">
            <IconBox icon={icon} />

            <div className="flex min-w-0 flex-col gap-1 wrap-anywhere">
                <p className="font-semibold text-pretty">{title}</p>
                {children}
                <p className="text-muted-foreground tabular-nums">{footer}</p>
            </div>
        </li>
    );
}
