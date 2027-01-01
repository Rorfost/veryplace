"use client";

import { Combobox as ComboboxPrimitive } from "@base-ui/react/combobox";
import { cn } from "cn";
import { CheckIcon } from "lucide-react";

/** Chooses one or more things from a list. The user can type to find one in a long list. */
const Picker = ComboboxPrimitive.Root;

function PickerTrigger(props: ComboboxPrimitive.Trigger.Props) {
    return <ComboboxPrimitive.Trigger data-slot="picker-trigger" {...props} />;
}

/** The window with the input and the list. */
function PickerContent({
    className,
    align = "start",
    ...props
}: ComboboxPrimitive.Popup.Props &
    Pick<ComboboxPrimitive.Positioner.Props, "align">) {
    return (
        <ComboboxPrimitive.Portal>
            <ComboboxPrimitive.Positioner
                align={align}
                sideOffset={6}
                collisionPadding={8}
                className="z-50 outline-none"
            >
                <ComboboxPrimitive.Popup
                    data-slot="picker-content"
                    className={cn(
                        "flex max-h-[min(24rem,var(--available-height))] w-72 max-w-(--available-width) origin-(--transform-origin) flex-col overflow-hidden rounded-xl border bg-popover text-popover-foreground shadow-overlay outline-none",
                        "transition-[opacity,scale] duration-150 ease-settle data-ending-style:scale-97 data-ending-style:opacity-0 data-starting-style:scale-97 data-starting-style:opacity-0 motion-reduce:transition-none",
                        className,
                    )}
                    {...props}
                />
            </ComboboxPrimitive.Positioner>
        </ComboboxPrimitive.Portal>
    );
}

function PickerInput({ className, ...props }: ComboboxPrimitive.Input.Props) {
    return (
        <ComboboxPrimitive.Input
            data-slot="picker-input"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            className={cn(
                // Text below 16 px makes phones zoom in when the user taps the input.
                "h-12 w-full shrink-0 border-b bg-transparent px-4.5 text-base outline-none placeholder:text-muted-foreground",
                className,
            )}
            {...props}
        />
    );
}

function PickerList({ className, ...props }: ComboboxPrimitive.List.Props) {
    return (
        <ComboboxPrimitive.List
            data-slot="picker-list"
            className={cn(
                "min-h-0 scroll-py-1.5 overflow-y-auto overscroll-contain p-1.5 data-empty:p-0",
                className,
            )}
            {...props}
        />
    );
}

/** A chosen one has a check at the end. */
function PickerItem({
    className,
    children,
    ...props
}: ComboboxPrimitive.Item.Props) {
    return (
        <ComboboxPrimitive.Item
            data-slot="picker-item"
            className={cn(
                "flex min-h-control cursor-pointer items-center gap-3 rounded-lg px-3 font-medium outline-none select-none data-disabled:cursor-not-allowed data-disabled:opacity-50 data-highlighted:bg-accent [&>svg]:size-5 [&>svg]:shrink-0 [&>svg]:text-muted-foreground",
                className,
            )}
            {...props}
        >
            {children}

            <ComboboxPrimitive.ItemIndicator className="ml-auto text-soft-foreground">
                <CheckIcon aria-hidden="true" className="size-5" />
            </ComboboxPrimitive.ItemIndicator>
        </ComboboxPrimitive.Item>
    );
}

export {
    Picker,
    PickerContent,
    PickerInput,
    PickerItem,
    PickerList,
    PickerTrigger,
};
