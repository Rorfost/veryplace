import Link from "next/link";
import { cn } from "cn";
import { Logo } from "@/components/logo";
import { SkipLink } from "@/components/skip-link";
import { Toaster } from "@/components/ui/toast";
import { XRay } from "@/features/developers/x-ray/x-ray";

type PageFrameProps = {
    /** Where the logo leads, such as "/dashboard". */
    startPage: string;
    /** For a part of VeryPlace with its own menu, such as "Admin area". */
    title?: string;
    sideMenu: React.ReactNode;
    /** At the top of a phone, on the right. */
    phoneTools?: React.ReactNode;
    phoneBar: React.ReactNode;
    children: React.ReactNode;
};

/**
 * A menu and the place for the page. It already has the <main>, so the pages do not add one.
 * "--page-x" and "--page-bottom" are the space around a page, for parts that must reach the edge.
 */
export function PageFrame({
    startPage,
    title,
    sideMenu,
    phoneTools,
    phoneBar,
    children,
}: PageFrameProps) {
    return (
        <div className="flex flex-1 flex-col md:grid md:grid-cols-[6rem_minmax(0,1fr)] lg:grid-cols-[15rem_minmax(0,1fr)]">
            <SkipLink />

            {sideMenu}

            <div className="flex min-w-0 flex-1 flex-col pb-16 md:pb-0">
                <header className="flex h-15 items-center justify-between gap-4 px-5 md:hidden">
                    <Link
                        href={startPage}
                        className="flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                    >
                        <Logo className="h-7 w-auto" />
                    </Link>

                    {title && (
                        <p className="font-medium text-muted-foreground">
                            {title}
                        </p>
                    )}

                    {phoneTools && (
                        <div className="flex items-center gap-1">
                            {phoneTools}
                        </div>
                    )}
                </header>

                <main
                    id="page"
                    // SkipLink moves the focus to here.
                    tabIndex={-1}
                    className={cn(
                        "@container flex flex-1 flex-col px-(--page-x) pt-6 pb-(--page-bottom) outline-none md:pt-10",
                        "[--page-bottom:--spacing(8)] md:[--page-bottom:--spacing(14)]",
                        "[--page-x:--spacing(5)] md:[--page-x:--spacing(8)]",
                        // On a very wide screen, the page is in the middle.
                        "lg:[--page-x:max(--spacing(14),calc((100vw-15rem-64rem)/2))]",
                        // On a phone, a part that gets the focus never hides behind the bar.
                        "max-md:**:scroll-mb-20",
                    )}
                >
                    {children}
                </main>

                <XRay />
            </div>

            {phoneBar}

            {/* On a phone, above the bar. */}
            <Toaster className="bottom-20 sm:bottom-20 md:bottom-6" />
        </div>
    );
}
