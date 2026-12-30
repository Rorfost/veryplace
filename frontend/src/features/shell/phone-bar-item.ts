import { cn } from "cn";

/** One place in the bar of a phone: an icon above a word. The open page has a small mark above it. */
export const phoneBarItem = cn(
    "group relative flex min-w-0 flex-auto cursor-pointer flex-col items-center justify-center gap-1 px-1 text-sm leading-tight font-medium text-muted-foreground hover:text-foreground aria-expanded:text-foreground",
    "focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring",
    "aria-current:font-semibold aria-current:text-foreground",
    "aria-current:before:absolute aria-current:before:top-0 aria-current:before:h-1 aria-current:before:w-10 aria-current:before:rounded-b-full aria-current:before:bg-primary",
);
