import { cn } from "cn";
import { CheckIcon } from "lucide-react";

type StepMarkProps = {
    number: number;
    name: string;
    isTicked: boolean;
    onChange: (isTicked: boolean) => void;
};

/**
 * Ticks off one step, only for the person who looks at it. It has a number, so nobody mixes it up
 * with the box of a task, which says for everybody that the task is done.
 */
export function StepMark({ number, name, isTicked, onChange }: StepMarkProps) {
    return (
        <button
            type="button"
            role="checkbox"
            aria-checked={isTicked}
            aria-label={`Step ${number}: ${name}`}
            onClick={() => onChange(!isTicked)}
            className={cn(
                "relative z-10 grid size-10 shrink-0 cursor-pointer place-items-center rounded-lg border-2 font-display font-bold tabular-nums transition-colors duration-150 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring motion-reduce:transition-none",
                isTicked
                    ? "border-primary bg-primary text-primary-foreground"
                    : "border-input text-muted-foreground hover:border-input-hover hover:text-foreground",
            )}
        >
            {isTicked ? (
                <CheckIcon aria-hidden="true" className="size-5" />
            ) : (
                number
            )}
        </button>
    );
}
