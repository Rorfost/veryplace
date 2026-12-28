"use client";

import { Checkbox as CheckboxPrimitive } from "@base-ui/react/checkbox";
import { cn } from "cn";
import { CheckIcon } from "lucide-react";

/** Put it inside a FieldLabel together with its text, so a tap on the text works too. */
function Checkbox({ className, ...props }: CheckboxPrimitive.Root.Props) {
    return (
        <CheckboxPrimitive.Root
            data-slot="checkbox"
            className={cn(
                "grid size-5 shrink-0 cursor-pointer place-items-center rounded-sm border border-input bg-card text-primary-foreground",
                "transition-[background-color,border-color] duration-150 motion-reduce:transition-none",
                "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
                "hover:border-input-hover data-checked:border-primary data-checked:bg-primary",
                "data-disabled:cursor-not-allowed data-disabled:opacity-50",
                "aria-invalid:border-error",
                className,
            )}
            {...props}
        >
            <CheckboxPrimitive.Indicator>
                <CheckIcon
                    aria-hidden="true"
                    strokeWidth={3}
                    className="size-3.5"
                />
            </CheckboxPrimitive.Indicator>
        </CheckboxPrimitive.Root>
    );
}

export { Checkbox };
