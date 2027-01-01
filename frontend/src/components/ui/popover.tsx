"use client";

import { Popover as PopoverPrimitive } from "@base-ui/react/popover";
import { cn } from "cn";
import { CheckIcon } from "lucide-react";

/** A small window that opens from a button, for more than a list of actions. */
const Popover = PopoverPrimitive.Root;

function PopoverTrigger(props: PopoverPrimitive.Trigger.Props) {
    return <PopoverPrimitive.Trigger data-slot="popover-trigger" {...props} />;
}

/** Give it an "aria-label", because it has no title. */
function PopoverContent({
    className,
    align = "start",
    ...props
}: PopoverPrimitive.Popup.Props &
    Pick<PopoverPrimitive.Positioner.Props, "align">) {
    return (
        <PopoverPrimitive.Portal>
            <PopoverPrimitive.Positioner
                align={align}
                sideOffset={6}
                collisionPadding={8}
                className="z-50 outline-none"
            >
                <PopoverPrimitive.Popup
                    data-slot="popover-content"
                    className={cn(
                        "max-h-(--available-height) w-80 max-w-(--available-width) origin-(--transform-origin) overflow-y-auto overscroll-contain rounded-xl border bg-popover p-1.5 text-popover-foreground shadow-overlay outline-none",
                        "transition-[opacity,scale] duration-150 ease-settle data-ending-style:scale-97 data-ending-style:opacity-0 data-starting-style:scale-97 data-starting-style:opacity-0 motion-reduce:transition-none",
                        className,
                    )}
                    {...props}
                />
            </PopoverPrimitive.Positioner>
        </PopoverPrimitive.Portal>
    );
}

type PopoverChoiceProps = Omit<
    React.ComponentProps<typeof PopoverPrimitive.Close>,
    "children"
> & {
    isChosen: boolean;
    /** A few words at the end of the line, such as the day of a date. */
    hint?: string;
    children: string;
};

/** One of several choices. The window closes after a click. */
function PopoverChoice({
    isChosen,
    hint,
    className,
    children,
    ...props
}: PopoverChoiceProps) {
    return (
        <PopoverPrimitive.Close
            data-slot="popover-choice"
            aria-pressed={isChosen}
            className={cn(
                "flex min-h-control w-full cursor-pointer items-center gap-3 rounded-lg px-3 text-left font-medium select-none hover:bg-accent focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-pressed:bg-soft aria-pressed:text-soft-foreground",
                className,
            )}
            {...props}
        >
            <span className="flex-1">{children}</span>{" "}
            {hint && (
                <span className="text-sm font-normal text-muted-foreground tabular-nums in-aria-pressed:text-inherit">
                    {hint}
                </span>
            )}
            {isChosen && (
                <CheckIcon aria-hidden="true" className="size-5 shrink-0" />
            )}
        </PopoverPrimitive.Close>
    );
}

export { Popover, PopoverChoice, PopoverContent, PopoverTrigger };
