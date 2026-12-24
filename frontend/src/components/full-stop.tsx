import { cn } from "cn";

type WithFullStopProps = {
    children: string;
    /** For the movement of the ball. */
    ballClassName?: string;
};

/**
 * The words of a large heading, with the ball of the logo as the full stop. The ball always stays
 * next to the last word. A word that is longer than the line can still break. On a Coral block the
 * ball is Cobalt, because Coral would disappear there.
 */
export function WithFullStop({ children, ballClassName }: WithFullStopProps) {
    const startOfLastWord = children.lastIndexOf(" ") + 1;

    return (
        <>
            {children.slice(0, startOfLastWord)}
            <span className="inline-block max-w-full">
                {children.slice(startOfLastWord)}
                <span
                    aria-hidden="true"
                    className={cn(
                        "ml-[0.06em] inline-block size-[0.21em] rounded-full bg-highlight in-data-[block=coral]:bg-brand",
                        ballClassName,
                    )}
                />
            </span>
        </>
    );
}
