import { cn } from "cn";
import { ChevronDownIcon } from "lucide-react";

type SectionHeadingProps = {
    title: string;
    /** How many things are in it. */
    count: number;
    isOpen: boolean;
    onToggle: () => void;
};

/** The name of a section. A click hides its things, or shows them again. */
export function SectionHeading({
    title,
    count,
    isOpen,
    onToggle,
}: SectionHeadingProps) {
    return (
        <h2 className="min-w-0 flex-1 font-display text-xl font-bold tracking-tight">
            <button
                type="button"
                aria-expanded={isOpen}
                onClick={onToggle}
                className="flex min-h-control w-full cursor-pointer items-center gap-2 rounded-sm text-left focus-visible:outline-2 focus-visible:outline-ring"
            >
                <ChevronDownIcon
                    aria-hidden="true"
                    className={cn(
                        "size-5 shrink-0 text-muted-foreground transition-transform duration-150 motion-reduce:transition-none",
                        !isOpen && "-rotate-90",
                    )}
                />
                <span dir="auto" className="min-w-0 wrap-anywhere">
                    {title}
                </span>
                {!isOpen && (
                    <span className="ml-1 font-sans text-base font-normal tracking-normal text-muted-foreground tabular-nums">
                        {count}
                    </span>
                )}
            </button>
        </h2>
    );
}
