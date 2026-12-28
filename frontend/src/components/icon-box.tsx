import type { LucideIcon } from "lucide-react";
import { cn } from "cn";

type IconBoxProps = {
    icon: LucideIcon;
    /**
     * "strong" is for the one item in a list that is special, such as this device, and "quiet" for
     * something that does not work anymore.
     */
    tone?: "soft" | "strong" | "warning" | "quiet";
    className?: string;
};

const tones = {
    soft: "bg-soft text-soft-foreground",
    strong: "bg-primary text-primary-foreground",
    warning: "bg-warning-soft text-warning",
    quiet: "bg-muted text-muted-foreground",
};

/**
 * The icon in front of an item in a list. Every kind of thing has its own icon, and all of them
 * have the same color. So a list stays calm, also when it has many kinds of things.
 */
export function IconBox({
    icon: Icon,
    tone = "soft",
    className,
}: IconBoxProps) {
    return (
        <span
            aria-hidden="true"
            className={cn(
                "grid size-10 shrink-0 place-items-center rounded-lg [&>svg]:size-1/2",
                tones[tone],
                className,
            )}
        >
            <Icon />
        </span>
    );
}
