import { cn } from "cn";

const COLUMNS = 20;
const leaves = Array.from({ length: 100 }, (_, index) => index);

/**
 * One hundred small leaves, and only the first one has a color. The others get theirs when somebody
 * is about to use a link with "data-opens-all" in the same "group". It is a picture only, so say
 * the same in words next to it.
 */
export function HundredLeaves({ className }: { className?: string }) {
    return (
        <div
            aria-hidden="true"
            className={cn("grid grid-cols-20 gap-1", className)}
        >
            {leaves.map((index) => (
                <span
                    key={index}
                    // The color runs from the left to the right.
                    style={{ transitionDelay: `${(index % COLUMNS) * 18}ms` }}
                    className={cn(
                        "aspect-3/4 rounded-[0.1875rem] transition-colors duration-300 motion-reduce:transition-none",
                        index === 0
                            ? "bg-mark"
                            : "bg-secondary-hover group-has-[[data-opens-all]:focus-visible]:bg-leaf-1 group-has-[[data-opens-all]:hover]:bg-leaf-1",
                    )}
                />
            ))}
        </div>
    );
}
