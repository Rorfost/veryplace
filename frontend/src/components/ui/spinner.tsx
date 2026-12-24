import { cn } from "cn";

/**
 * A ring with a part that runs around it. It has no text, so use it next to words that say what is
 * happening, or use LoadingIndicator. When you know how much is done, use Progress.
 */
function Spinner({ className, ...props }: React.ComponentProps<"svg">) {
    return (
        <svg
            data-slot="spinner"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2.5"
            strokeLinecap="round"
            aria-hidden="true"
            className={cn(
                "size-5 shrink-0 animate-spinner motion-reduce:animate-breathe",
                className,
            )}
            {...props}
        >
            <circle cx="12" cy="12" r="9.5" opacity="0.2" />

            {/* Almost one third of the ring. With pathLength, the whole ring counts as 100. */}
            <circle
                cx="12"
                cy="12"
                r="9.5"
                pathLength="100"
                strokeDasharray="30 70"
            />
        </svg>
    );
}

/** Shows that a part of the page is loading. Say what, such as "Loading your notes…". */
function LoadingIndicator({
    className,
    children = "Loading…",
    ...props
}: React.ComponentProps<"div">) {
    return (
        <div
            data-slot="loading-indicator"
            role="status"
            className={cn(
                "flex items-center gap-3 text-base text-muted-foreground",
                className,
            )}
            {...props}
        >
            <Spinner />
            {children}
        </div>
    );
}

export { LoadingIndicator, Spinner };
