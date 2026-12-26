"use client";

import { useId } from "react";
import { Radio } from "@base-ui/react/radio";
import { RadioGroup } from "@base-ui/react/radio-group";
import { cn } from "cn";

type ChoiceGroupProps<Value extends string> = {
    options: readonly { value: Value; label: string }[];
    value: Value;
    onValueChange: (value: Value) => void;
    /** Says what the user chooses, when there is no FieldLabel. */
    "aria-label"?: string;
    /** Such as the number of columns. */
    className?: string;
};

/**
 * One choice out of a few, and all of them are visible. The arrow keys move between them. Inside a
 * Field, it gets its label and error by itself.
 */
function ChoiceGroup<Value extends string>({
    options,
    onValueChange,
    className,
    ...props
}: ChoiceGroupProps<Value>) {
    const id = useId();

    return (
        <RadioGroup<Value>
            data-slot="choice-group"
            onValueChange={(value) => onValueChange(value)}
            className={cn("flex flex-wrap gap-2", className)}
            {...props}
        >
            {options.map(({ value, label }, index) => (
                <Radio.Root
                    key={value}
                    value={value}
                    // Without it, the FieldLabel would name each choice too.
                    aria-labelledby={`${id}-${index}`}
                    className={cn(
                        "flex h-11 cursor-pointer items-center justify-center rounded-lg border border-input bg-card px-3 text-base whitespace-nowrap select-none",
                        "transition-[background-color,border-color,color] duration-150 motion-reduce:transition-none",
                        "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
                        "hover:border-input-hover data-checked:border-primary data-checked:bg-soft data-checked:font-semibold data-checked:text-soft-foreground",
                        "data-disabled:cursor-not-allowed data-disabled:opacity-50",
                    )}
                >
                    <span id={`${id}-${index}`}>{label}</span>
                </Radio.Root>
            ))}
        </RadioGroup>
    );
}

export { ChoiceGroup };
