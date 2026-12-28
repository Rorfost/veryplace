"use client";

import { Field as FieldPrimitive } from "@base-ui/react/field";
import { cn } from "cn";
import { CircleAlertIcon } from "lucide-react";

/** Keeps the same space between all fields of a form. */
function FieldGroup({ className, ...props }: React.ComponentProps<"div">) {
    return (
        <div
            data-slot="field-group"
            className={cn("flex w-full flex-col gap-6", className)}
            {...props}
        />
    );
}

/**
 * One input with its label, help text and error. It connects them for screen readers, so no IDs
 * are needed. Set "invalid" when the value is wrong, and "disabled" when it cannot be changed.
 */
function Field({ className, ...props }: FieldPrimitive.Root.Props) {
    return (
        <FieldPrimitive.Root
            data-slot="field"
            className={cn("group/field flex w-full flex-col gap-2", className)}
            {...props}
        />
    );
}

function FieldLabel({ className, ...props }: FieldPrimitive.Label.Props) {
    return (
        <FieldPrimitive.Label
            data-slot="field-label"
            className={cn(
                "w-fit text-base leading-snug font-medium text-foreground data-disabled:text-muted-foreground",
                className,
            )}
            {...props}
        />
    );
}

function FieldDescription({
    className,
    ...props
}: FieldPrimitive.Description.Props) {
    return (
        <FieldPrimitive.Description
            data-slot="field-description"
            className={cn(
                "text-sm text-pretty text-muted-foreground",
                className,
            )}
            {...props}
        />
    );
}

/** Shows the error text. Without text it shows nothing, so it can always stay in the form. */
function FieldError({
    className,
    children,
    ...props
}: React.ComponentProps<"div">) {
    if (!children) {
        return null;
    }

    return (
        <FieldPrimitive.Error
            match
            data-slot="field-error"
            role="alert"
            className={cn(
                "flex gap-1.5 text-sm font-medium text-error",
                className,
            )}
            {...props}
        >
            <CircleAlertIcon
                aria-hidden="true"
                className="mt-0.5 size-4 shrink-0"
            />
            <span>{children}</span>
        </FieldPrimitive.Error>
    );
}

export { Field, FieldDescription, FieldError, FieldGroup, FieldLabel };
