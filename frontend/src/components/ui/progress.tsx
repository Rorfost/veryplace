"use client";

import { Progress as ProgressPrimitive } from "@base-ui/react/progress";
import { cn } from "cn";

type ProgressProps = {
    /** What is happening, such as "Uploading photo.jpg". */
    label: string;

    /** How much is done, from 0 to 100. Use null when nobody can know it yet. */
    value: number | null;

    /** More about what is left, such as "8 MB of 19 MB" or "2 of 5 files". */
    detail?: string;

    className?: string;
};

/**
 * Shows how much of a longer task is done, so the user knows how much is left. For a short wait,
 * use LoadingIndicator.
 */
function Progress({ label, value, detail, className }: ProgressProps) {
    // Rounding up would say "100%" before the task is done.
    const percent = value === null ? null : Math.floor(value);

    return (
        <ProgressPrimitive.Root
            data-slot="progress"
            value={percent}
            className={cn("flex w-full flex-col gap-2", className)}
        >
            <div className="flex items-baseline justify-between gap-4">
                <ProgressPrimitive.Label className="min-w-0 text-base font-medium wrap-break-word">
                    {label}
                </ProgressPrimitive.Label>

                {percent !== null && (
                    <ProgressPrimitive.Value className="text-base font-semibold tabular-nums">
                        {() => `${percent}%`}
                    </ProgressPrimitive.Value>
                )}
            </div>

            <ProgressPrimitive.Track className="h-2 overflow-hidden rounded-full bg-secondary-hover">
                <ProgressPrimitive.Indicator className="h-full rounded-full bg-primary transition-[width] duration-300 ease-out data-indeterminate:w-1/3 data-indeterminate:animate-slide motion-reduce:transition-none motion-reduce:data-indeterminate:w-full motion-reduce:data-indeterminate:animate-breathe" />
            </ProgressPrimitive.Track>

            {detail && (
                <p className="text-sm text-muted-foreground tabular-nums">
                    {detail}
                </p>
            )}
        </ProgressPrimitive.Root>
    );
}

export { Progress };
