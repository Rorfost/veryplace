import { ViewTransition } from "react";
import { cn } from "cn";
import { ThemeToggle } from "@/components/theme-toggle";
import { AuthSide, type AuthSideProps } from "./auth-side";

type AuthFrameProps = AuthSideProps & {
    /** Where the navy side is on large screens. On small ones it is above the form. */
    side: "left" | "right";
    children: React.ReactNode;
};

/**
 * The page around every form of an account: a navy side with a few words and the fan, and the form.
 * When the next page has a navy side too, it moves to its new place.
 */
export function AuthFrame({ side, children, ...sideProps }: AuthFrameProps) {
    const isLeft = side === "left";

    return (
        <div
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
                    <AuthSide {...sideProps} />
                </div>
            </ViewTransition>

            <ViewTransition
                name="auth-form"
                share="auth-form"
                enter="page"
                exit="page"
                default="none"
            >
                <div className="flex min-w-0 flex-col px-5 pb-10 sm:px-8 lg:px-12 lg:pt-3 lg:pb-8">
                    <header className="hidden min-h-14 items-center justify-end lg:flex">
                        <ThemeToggle />
                    </header>

                    <main className="mx-auto w-full max-w-104 pt-9 lg:my-auto lg:py-4">
                        {children}
                    </main>
                </div>
            </ViewTransition>
        </div>
    );
}
