import { ViewTransition } from "react";
import Link from "next/link";
import { cn } from "cn";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";

type AuthFrameProps = {
    /** An "AuthWall". */
    wall: React.ReactNode;
    /** The side of the wall on large screens. On small ones it is above the form. */
    wallSide: "left" | "right";
    children: React.ReactNode;
};

/**
 * The page around every form of an account: a wall of tiles on one side and the form on the other.
 * When the next page has a wall too, the wall moves to its new side.
 */
export function AuthFrame({ wall, wallSide, children }: AuthFrameProps) {
    const isWallLeft = wallSide === "left";

    return (
        <div className="relative grid flex-1 grid-rows-[auto_1fr] lg:min-h-svh lg:grid-cols-2 lg:grid-rows-1">
            <ViewTransition
                name="auth-wall"
                share="auth-wall"
                enter="page"
                exit="page"
                default="none"
            >
                <div className={cn("min-w-0", !isWallLeft && "lg:order-last")}>
                    {wall}
                </div>
            </ViewTransition>

            <ViewTransition
                name="auth-form"
                share="auth-form"
                enter="page"
                exit="page"
                default="none"
            >
                <div className="flex min-w-0 flex-col px-5 pb-10 sm:px-6 lg:px-10 lg:pt-3.5 lg:pb-8">
                    {/* On small screens, the button for the theme is on the dark bar above the wall. */}
                    <header className="absolute top-2 right-3 flex items-center text-(--vp-cloud) lg:static lg:min-h-14 lg:justify-end lg:text-foreground">
                        {!isWallLeft && (
                            <Link
                                href="/"
                                className="mr-auto hidden rounded-sm lg:block"
                            >
                                <Logo className="h-6.5 w-auto" />
                            </Link>
                        )}

                        <ThemeToggle className="text-inherit max-lg:not-data-disabled:hover:bg-(--vp-cloud)/15" />
                    </header>

                    <main className="mx-auto w-full max-w-100 pt-9 lg:my-auto lg:py-4">
                        {children}
                    </main>
                </div>
            </ViewTransition>
        </div>
    );
}
