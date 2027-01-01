"use client";

import { Slider as SliderPrimitive } from "@base-ui/react/slider";
import { cn } from "cn";

type SliderProps = SliderPrimitive.Root.Props<number> & {
    /** What the user changes, such as "Zoom". */
    label: string;
};

/** Chooses a value between two ends, with a finger, the mouse or the arrow keys. */
function Slider({ label, className, ...props }: SliderProps) {
    return (
        <SliderPrimitive.Root
            data-slot="slider"
            className={cn("flex items-center gap-4", className)}
            {...props}
        >
            <SliderPrimitive.Label className="font-medium">
                {label}
            </SliderPrimitive.Label>

            {/* The line is thin, but the area that reacts to a finger is 44 px high. */}
            <SliderPrimitive.Control className="flex h-control min-w-0 flex-1 cursor-pointer touch-none items-center px-2.5 select-none data-disabled:cursor-not-allowed data-disabled:opacity-50">
                <SliderPrimitive.Track className="h-1.5 w-full rounded-full bg-input/40">
                    <SliderPrimitive.Indicator className="rounded-full bg-primary" />
                    <SliderPrimitive.Thumb className="size-5 rounded-full bg-primary ring-3 ring-popover has-focus-visible:outline-2 has-focus-visible:outline-offset-3 has-focus-visible:outline-ring" />
                </SliderPrimitive.Track>
            </SliderPrimitive.Control>
        </SliderPrimitive.Root>
    );
}

export { Slider };
