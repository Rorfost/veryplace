import Link from "next/link";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";

/** The top of a page that has no menu. */
export function PublicHeader() {
    return (
        <header className="flex h-16 items-center justify-between px-5 sm:px-8 lg:px-12">
            <Link
                href="/"
                className="flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
            >
                <Logo className="h-7 w-auto" />
            </Link>

            <ThemeToggle />
        </header>
    );
}
