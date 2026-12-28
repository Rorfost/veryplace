"use client";

import { Meter as MeterPrimitive } from "@base-ui/react/meter";
import { cn } from "cn";
import { TriangleAlertIcon } from "lucide-react";

/** In percent. The backend warns the team at the same levels. */
const ALMOST_FULL = 80;

type MeterProps = {
    /** What has the limit, such as "Files". */
    label: string;

    used: number;
    max: number;

    /** The same in words, such as "1.2 GB of 2.7 GB". */
    detail: string;

    className?: string;
};

/** Shows how much of something limited is used, such as space. For a task that runs, use Progress. */
function Meter({ label, used, max, detail, className }: MeterProps) {
    const percent = (used / max) * 100;
    const isAlmostFull = percent >= ALMOST_FULL;

    return (
        <MeterPrimitive.Root
            data-slot="meter"
            // A bar cannot be longer than its place, but the words say the real number.
            value={Math.min(percent, 100)}
            aria-valuetext={`${detail}, ${toPercent(percent)}`}
            className={cn("flex w-full flex-col gap-2", className)}
        >
            <div className="flex items-baseline justify-between gap-4">
                <MeterPrimitive.Label className="min-w-0 text-base font-medium">
                    {label}
                </MeterPrimitive.Label>

                <span className="text-base font-semibold tabular-nums">
                    {toPercent(percent)}
                </span>
            </div>

            <MeterPrimitive.Track className="h-2 overflow-hidden rounded-full bg-secondary-hover">
                <MeterPrimitive.Indicator
                    className={cn(
                        "h-full rounded-full",
                        isAlmostFull ? "bg-warning" : "bg-primary",
                    )}
                />
            </MeterPrimitive.Track>

            <p className="flex flex-wrap justify-between gap-x-4 text-sm text-muted-foreground tabular-nums">
                {detail}

                {isAlmostFull && (
                    <span className="flex items-center gap-1.5 font-medium text-warning">
                        <TriangleAlertIcon
                            aria-hidden="true"
                            className="size-4"
                        />
                        {percent < 100 ? "Almost full" : "Full"}
                    </span>
                )}
            </p>
        </MeterPrimitive.Root>
    );
}

/** A little is not nothing, and "100%" is only for full. */
function toPercent(percent: number) {
    if (percent > 0 && percent < 1) {
        return "Less than 1%";
    }

    return `${Math.floor(percent)}%`;
}

export { Meter };
