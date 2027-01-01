import { cva } from "class-variance-authority";

/** The look of a button. It has its own file, so links on the server can use it too. */
export const buttonVariants = cva(
    [
        "relative inline-flex shrink-0 cursor-pointer items-center justify-center rounded-lg border border-transparent font-semibold whitespace-nowrap select-none",
        "transition-[background-color,border-color,color,translate] duration-150 active:translate-y-px motion-reduce:transition-none motion-reduce:active:translate-y-0",
        "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
        "data-disabled:cursor-not-allowed data-disabled:opacity-50 data-disabled:active:translate-y-0",
        "data-loading:cursor-progress data-loading:opacity-80",
        "[&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4.5",
        // While loading, the spinner takes the place of the icon.
        "data-loading:[&_svg:not([data-slot=spinner])]:hidden",
    ],
    {
        variants: {
            variant: {
                default:
                    "bg-primary text-primary-foreground not-data-disabled:hover:bg-primary-hover",
                secondary:
                    "bg-secondary text-secondary-foreground not-data-disabled:hover:bg-secondary-hover",
                outline:
                    "border-border bg-card text-foreground not-data-disabled:hover:bg-muted",
                ghost: "text-foreground not-data-disabled:hover:bg-muted aria-expanded:bg-muted",
                destructive:
                    "bg-destructive text-destructive-foreground not-data-disabled:hover:bg-destructive-hover",
                link: "text-link underline decoration-1 underline-offset-4 not-data-disabled:hover:decoration-2",
            },
            size: {
                default:
                    "h-button gap-2 px-3.5 text-base after:absolute after:-inset-0.5",
                // Looks smaller, but the area that reacts to a finger is still 44 px high.
                sm: "h-button-sm gap-1.5 px-2.5 text-sm after:absolute after:-inset-1.25 [&_svg:not([class*='size-'])]:size-4",
                lg: "h-button-lg gap-2 px-5 text-base",
                icon: "size-button after:absolute after:-inset-0.5",
                "icon-sm":
                    "size-button-sm after:absolute after:-inset-1.25 [&_svg:not([class*='size-'])]:size-4",
            },
        },
        defaultVariants: {
            variant: "default",
            size: "default",
        },
    },
);
