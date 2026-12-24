import { cn } from "cn";
import { CheckIcon } from "lucide-react";

/** The circle in front of a task. Its size and colors come from "className". */
export function CheckCircle({
    isChecked,
    className,
}: {
    isChecked: boolean;
    className?: string;
}) {
    return (
        <span
            aria-hidden="true"
            className={cn(
                "grid shrink-0 place-items-center rounded-full border transition-colors duration-200 motion-reduce:transition-none",
                className,
            )}
        >
            <CheckIcon
                strokeWidth={3.5}
                className={cn(
                    "size-[70%] transition-[opacity,scale] duration-250 ease-settle motion-reduce:transition-none",
                    !isChecked && "scale-40 opacity-0",
                )}
            />
        </span>
    );
}
