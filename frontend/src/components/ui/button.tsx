"use client";

import { Button as ButtonPrimitive } from "@base-ui/react/button";
import type { VariantProps } from "class-variance-authority";
import { cn } from "cn";
import { buttonVariants } from "@/components/ui/button-variants";
import { Spinner } from "@/components/ui/spinner";

type ButtonProps = ButtonPrimitive.Props &
    VariantProps<typeof buttonVariants> & {
        /** Shows a spinner and stops more clicks. The button keeps the keyboard focus. */
        loading?: boolean;
    };

function Button({
    className,
    variant,
    size,
    loading = false,
    disabled,
    focusableWhenDisabled,
    children,
    ...props
}: ButtonProps) {
    return (
        <ButtonPrimitive
            data-slot="button"
            data-loading={loading ? "" : undefined}
            aria-busy={loading || undefined}
            disabled={disabled || loading}
            focusableWhenDisabled={focusableWhenDisabled ?? loading}
            className={cn(buttonVariants({ variant, size }), className)}
            {...props}
        >
            {loading && <Spinner />}
            {children}
        </ButtonPrimitive>
    );
}

export { Button, type ButtonProps };
