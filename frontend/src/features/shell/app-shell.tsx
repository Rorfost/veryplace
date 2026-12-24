import Link from "next/link";
import { cn } from "cn";
import { Logo } from "@/components/logo";
import { buttonVariants } from "@/components/ui/button-variants";
import { Toaster } from "@/components/ui/toast";
import { PhoneBar } from "./phone-bar";
import { SideMenu } from "./side-menu";

/**
 * Around every page after the login: the menu and the place for the page. It already has the
 * <main>, so the pages do not add one. "--page-x" and "--page-bottom" are the space around a page,
 * for parts that must reach the edge.
 */
export function AppShell({ children }: { children: React.ReactNode }) {
    return (
        <div className="flex flex-1 flex-col md:grid md:grid-cols-[6rem_minmax(0,1fr)] lg:grid-cols-[16.5rem_minmax(0,1fr)]">
            <a
                href="#page"
                className={cn(
                    buttonVariants(),
                    "fixed top-3 left-1/2 z-50 -translate-x-1/2 not-focus:sr-only",
                )}
            >
                Skip to the page
            </a>

            <SideMenu />

            <div className="flex min-w-0 flex-1 flex-col pb-16 md:pb-0">
                <header className="flex h-15 items-center px-5 md:hidden">
                    <Link
                        href="/dashboard"
                        className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                    >
                        <Logo className="h-6.5 w-auto" />
                    </Link>
                </header>

                <main
                    id="page"
                    // The link above moves the focus to here.
                    tabIndex={-1}
                    className={cn(
                        "@container flex flex-1 flex-col px-(--page-x) pt-6 pb-(--page-bottom) outline-none md:pt-10",
                        "[--page-bottom:--spacing(8)] md:[--page-bottom:--spacing(14)]",
                        "[--page-x:--spacing(5)] md:[--page-x:--spacing(8)] lg:[--page-x:--spacing(14)]",
                        // On a phone, a part that gets the focus never hides behind the bar.
                        "max-md:**:scroll-mb-20",
                    )}
                >
                    {children}
                </main>
            </div>

            <PhoneBar />

            {/* On a phone, above the bar. */}
            <Toaster className="bottom-20 sm:bottom-20 md:bottom-6" />
        </div>
    );
}
