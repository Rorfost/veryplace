"use client";

import { useState } from "react";
import { cn } from "cn";
import { EyeIcon, EyeOffIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

type PasswordInputProps = Omit<React.ComponentProps<typeof Input>, "type"> & {
    /** Tells the parent when the user shows or hides the password. */
    onVisibilityChange?: (isVisible: boolean) => void;
};

/**
 * An input for a password, with a button to show or hide it. Set "autoComplete" to
 * "current-password" for login and to "new-password" for sign-up, so password managers can help. A
 * password that is not for the account is also a "new-password", so no browser fills in the login.
 */
function PasswordInput({
    className,
    disabled,
    onVisibilityChange,
    ...props
}: PasswordInputProps) {
    const [isVisible, setIsVisible] = useState(false);
    const Icon = isVisible ? EyeOffIcon : EyeIcon;

    function toggleVisibility() {
        setIsVisible(!isVisible);
        onVisibilityChange?.(!isVisible);
    }

    return (
        <div data-slot="password-input" className="relative">
            <Input
                type={isVisible ? "text" : "password"}
                disabled={disabled}
                // Some browsers send visible text to a spelling service.
                spellCheck={false}
                autoCapitalize="none"
                autoCorrect="off"
                className={cn(
                    // Edge adds its own button to show the password.
                    "peer pr-12 [&::-ms-reveal]:hidden",
                    className,
                )}
                {...props}
            />

            <Button
                variant="ghost"
                size="icon"
                aria-label={isVisible ? "Hide password" : "Show password"}
                onClick={toggleVisibility}
                // Smaller than the input, so its border stays visible. The area to tap is still 44 px.
                className="absolute top-0.5 right-0.5 size-[calc(var(--spacing-control)-0.25rem)] rounded-md text-muted-foreground peer-disabled:hidden after:absolute after:-inset-0.75"
            >
                <Icon aria-hidden="true" />
            </Button>
        </div>
    );
}

export { PasswordInput };
