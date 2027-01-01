import Link from "next/link";
import { Logo } from "@/components/logo";
import { SkipLink } from "@/components/skip-link";
import { ThemeToggle } from "@/components/theme-toggle";
import { ButtonLink } from "@/components/ui/button-link";
import { Toaster } from "@/components/ui/toast";

const width = "mx-auto w-full max-w-5xl px-5 sm:px-8";

/** Around a page that everybody can open, for somebody without a login. */
export function VisitorFrame({ children }: { children: React.ReactNode }) {
    return (
        <div className="flex flex-1 flex-col">
            <SkipLink />

            <header className="border-b">
                <div className={`${width} flex h-15 items-center gap-2`}>
                    <Link
                        href="/"
                        className="flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                    >
                        <Logo className="h-7 w-auto max-sm:h-6" />
                    </Link>
                    <Link
                        href="/discover"
                        className="ml-4 flex min-h-control items-center rounded-sm font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring max-sm:hidden"
                    >
                        Discover
                    </Link>
                    <div className="ml-auto">
                        <ThemeToggle />
                    </div>
                    <ButtonLink href="/login" variant="ghost">
                        Log in
                    </ButtonLink>
                    <ButtonLink href="/signup" className="max-sm:hidden">
                        Get started
                    </ButtonLink>
                </div>
            </header>

            {/* SkipLink moves the focus to here. */}
            <main
                id="page"
                tabIndex={-1}
                className={`${width} @container flex flex-1 flex-col pt-7 pb-14 outline-none`}
            >
                {children}
            </main>

            <Toaster />
        </div>
    );
}
