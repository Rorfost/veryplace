import { cn } from "cn";

/** The backend counts only up to this number. */
const MAX_COUNT = 30;

type NewsProps = { count?: number; className?: string };

/** How many things on a page are new. Without something new, it shows nothing. */
export function News({ count = 0, className }: NewsProps) {
    if (count === 0) {
        return null;
    }

    return (
        <span
            className={cn(
                "grid h-6 min-w-6 place-items-center rounded-md bg-primary px-1.5 text-sm font-semibold tracking-normal text-primary-foreground tabular-nums",
                className,
            )}
        >
            {count < MAX_COUNT ? count : `${MAX_COUNT}+`}
            <span className="sr-only"> new</span>
        </span>
    );
}
