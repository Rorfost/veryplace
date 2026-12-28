"use client";

import { useId } from "react";
import { Radio } from "@base-ui/react/radio";
import { RadioGroup } from "@base-ui/react/radio-group";
import { cn } from "cn";

type ChoiceGroupProps<Value extends string> = {
    options: readonly {
        value: Value;
        label: string;
        /** A few words below the label, when the label alone is not clear. */
        description?: string;
    }[];
    /** Null when nothing is chosen yet. */
    value: Value | null;
    onValueChange: (value: Value) => void;
    /** Says what the user chooses, when there is no FieldLabel. */
    "aria-label"?: string;
    /** Such as the number of columns. */
    className?: string;
    /** The first choice, for a form that moves the focus here when nothing is chosen. */
    ref?: React.Ref<HTMLElement>;
};

/**
 * One choice out of a few, and all of them are visible. The arrow keys move between them. Inside a
 * Field, it gets its label and error by itself.
 */
function ChoiceGroup<Value extends string>({
    options,
    onValueChange,
    className,
    ref,
    ...props
}: ChoiceGroupProps<Value>) {
    const id = useId();

    return (
        <RadioGroup<Value | null>
            data-slot="choice-group"
            onValueChange={(value) => value !== null && onValueChange(value)}
            className={cn("flex flex-wrap gap-2", className)}
            {...props}
        >
            {options.map(({ value, label, description }, index) => (
                <Radio.Root
                    key={value}
                    ref={index === 0 ? ref : undefined}
                    value={value}
                    // Without it, the FieldLabel would name each choice too.
                    aria-labelledby={`${id}-${index}`}
                    aria-describedby={
                        description && `${id}-${index}-description`
                    }
                    className={cn(
                        "flex min-h-11 cursor-pointer justify-center rounded-lg border border-input bg-card px-3 text-base select-none",
                        description
                            ? "flex-col gap-0.5 py-2.5"
                            : "items-center whitespace-nowrap",
                        "transition-[background-color,border-color,color] duration-150 motion-reduce:transition-none",
                        "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring",
                        "hover:border-input-hover data-checked:border-primary data-checked:bg-soft data-checked:font-semibold data-checked:text-soft-foreground",
                        "data-disabled:cursor-not-allowed data-disabled:opacity-50",
                    )}
                >
                    <span id={`${id}-${index}`}>{label}</span>
                    {description && (
                        <span
                            id={`${id}-${index}-description`}
                            className="text-sm font-normal text-pretty text-muted-foreground"
                        >
                            {description}
                        </span>
                    )}
                </Radio.Root>
            ))}
        </RadioGroup>
    );
}

export { ChoiceGroup };
