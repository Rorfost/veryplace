import { cn } from "cn";

/** The colors of the four leaves of the logo, from the back to the front. */
export const leafColors = [
    "bg-leaf-1 text-leaf-1-foreground",
    "bg-leaf-2 text-leaf-2-foreground",
    "bg-leaf-3 text-leaf-3-foreground",
    "bg-leaf-4 text-leaf-4-foreground",
];

/** Each leaf leans a little, and never exactly like the one next to it. */
export const leafLeans = ["rotate-5", "rotate-2", "rotate-7", "rotate-3"];

/**
 * A line with leaves that stand on it, as wide as its container. It is a picture only, so say the
 * same in words next to it.
 */
export function Shelf({ className, ...props }: React.ComponentProps<"div">) {
    return (
        <div
            aria-hidden="true"
            className={cn(
                "flex h-26 items-end gap-3 overflow-hidden border-b-3 border-foreground",
                className,
            )}
            {...props}
        />
    );
}

type LeafProps = {
    /** Which leaf of the logo it is, from 0 to 3. */
    layer?: number;
    /** "low" means that nothing is here yet, "fallen" that something does not work. */
    position?: "up" | "low" | "fallen";
    /** An icon. */
    children?: React.ReactNode;
};

/** One leaf on a Shelf. It comes up from behind the line when its thing is there. */
export function Leaf({ layer = 3, position = "up", children }: LeafProps) {
    if (position === "fallen") {
        return (
            <span
                className={cn(
                    "folded flex h-14 w-23 items-center justify-end rounded-[0.875rem] pr-3.5 motion-safe:animate-fall [&_svg]:size-6 [&_svg]:rotate-90",
                    leafColors[layer],
                )}
            >
                {children}
            </span>
        );
    }

    return (
        <span
            className={cn(
                "folded flex h-23 w-14 origin-bottom-left justify-center rounded-t-[0.875rem] pt-3.5 transition-[translate,rotate,background-color,color] duration-700 ease-settle motion-reduce:transition-none [&_svg]:size-6",
                position === "up"
                    ? cn(leafColors[layer], leafLeans[layer])
                    : "translate-y-11 bg-secondary-hover text-muted-foreground after:bg-input/50",
            )}
        >
            {children}
        </span>
    );
}
