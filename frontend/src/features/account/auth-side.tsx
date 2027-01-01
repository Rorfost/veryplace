import Link from "next/link";
import { Fan, type FanLeaves } from "@/components/fan";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";

export type AuthSideProps = {
    /**
     * Up to 18 letters, so they fit on one line. Only on large screens, and not the heading of the
     * page, which is above the form.
     */
    words: string;
    /** One sentence below the words. */
    text: string;
    /** The steps of the form. The fan opens a little more with each one that is done. */
    leaves: FanLeaves;
    /** The name of the leaf that stands out of the fan. */
    leafUp?: string;
    /** A new value lets the fan say "no" once, after something in the form was wrong. */
    problem?: React.Key;
};

/**
 * The side with the fan on an account page. On small screens it has only the logo and the top of the fan, so
 * there is one heading and the form is easy to reach.
 */
export function AuthSide({
    words,
    text,
    leaves,
    leafUp,
    problem,
}: AuthSideProps) {
    return (
        <aside
            aria-label="About VeryPlace"
            className="flex h-full flex-col overflow-hidden lg:sticky lg:top-0 lg:h-svh"
        >
            <header className="flex h-16 shrink-0 items-center justify-between px-5 sm:px-8 lg:h-20 lg:px-12">
                <Link
                    href="/"
                    className="flex min-h-control items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <Logo className="h-7 w-auto lg:h-8" />
                </Link>

                <ThemeToggle className="lg:hidden" />
            </header>

            <div className="px-12 pt-[4vh] max-lg:hidden">
                <div className="@container">
                    <p className="font-display text-[min(11.5cqw,5.25rem)] leading-none font-bold tracking-tight whitespace-nowrap">
                        {words}
                    </p>
                </div>
                <p className="mt-4 max-w-md text-lg text-pretty text-muted-foreground short:text-base">
                    {text}
                </p>
            </div>

            {/*
             * On large screens the fan is as large as the free space. On small ones it looks out from
             * behind the form, but only when the screen is high enough for both.
             */}
            <div className="flex h-24 justify-center max-lg:short:hidden sm:h-34 lg:@container-size lg:mx-6 lg:mt-6 lg:mb-8 lg:h-auto lg:min-h-0 lg:flex-1 lg:items-end">
                <Fan
                    leaves={leaves}
                    raised={leafUp}
                    problem={problem}
                    className="[--leaf:3.5rem] max-lg:mt-1 sm:[--leaf:5.5rem] lg:[--leaf:min(21cqw,28cqh)]"
                />
            </div>
        </aside>
    );
}
