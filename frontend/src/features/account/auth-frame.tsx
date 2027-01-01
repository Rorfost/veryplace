"use client";

import { useState, ViewTransition } from "react";
import { cn } from "cn";
import { ThemeToggle } from "@/components/theme-toggle";
import { AuthSide, type AuthSideProps } from "./auth-side";

type AuthFrameProps = AuthSideProps & {
    /** Where the side with the fan is on large screens. On small ones it is above the form. */
    side: "left" | "right";
    children: React.ReactNode;
};

/**
 * The page around every form of an account: a side with a few words and the fan, and the form. When
 * the next page has such a side too, it moves to its new place.
 *
 * While the user is in a field, the leaf with the same name stands out, and not "leafUp".
 */
export function AuthFrame({
    side,
    leafUp,
    children,
    ...sideProps
}: AuthFrameProps) {
    const [fieldInUse, setFieldInUse] = useState<string | null>(null);
    const isLeft = side === "left";

    return (
        <div
            data-roomy
            className={cn(
                "relative grid flex-1 grid-rows-[auto_1fr] lg:min-h-svh lg:grid-rows-1",
                isLeft
                    ? "lg:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]"
                    : "lg:grid-cols-[minmax(0,6fr)_minmax(0,5fr)]",
            )}
        >
            <ViewTransition
                name="auth-side"
                share="auth-side"
                enter="page"
                exit="page"
                default="none"
            >
                <div
                    data-field="brand"
                    className={cn("min-w-0", !isLeft && "lg:order-last")}
                >
                    <AuthSide {...sideProps} leafUp={fieldInUse ?? leafUp} />
                </div>
            </ViewTransition>

            <ViewTransition
                name="auth-form"
                share="auth-form"
                enter="page"
                exit="page"
                default="none"
            >
                <div className="relative flex min-w-0 flex-col px-5 pb-10 sm:px-8 lg:px-12 lg:pb-0 max-lg:short:pb-3">
                    {/* Next to the heading, so it takes no space from the form. */}
                    <header className="absolute top-3 right-12 hidden min-h-14 items-center lg:flex">
                        <ThemeToggle />
                    </header>

                    <main
                        onFocus={({ target }) =>
                            setFieldInUse(target.getAttribute("name"))
                        }
                        onBlur={() => setFieldInUse(null)}
                        className="mx-auto w-full max-w-104 pt-8 lg:my-auto lg:py-6 max-lg:short:pt-4"
                    >
                        {children}
                    </main>
                </div>
            </ViewTransition>
        </div>
    );
}
