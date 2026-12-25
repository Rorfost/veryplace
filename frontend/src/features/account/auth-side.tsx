import Link from "next/link";
import { Fan, type FanLeaf } from "@/components/fan";
import { Logo } from "@/components/logo";
import { ThemeToggle } from "@/components/theme-toggle";

export type AuthSideProps = {
    /** Large words, only on large screens. The heading of the page is above the form. */
    words: string;
    /** One sentence below the words. */
    text: string;
    /** The parts of the form. The fan opens a little more with each one that is right. */
    leaves: FanLeaf[];
    /** A new value lets the fan say "no" once, after something in the form was wrong. */
    problem?: React.Key;
};

/**
 * The navy side of an account page. On small screens it has only the logo, so there is one heading
 * and the form is easy to reach.
 */
export function AuthSide({ words, text, leaves, problem }: AuthSideProps) {
    return (
        <div className="flex h-full flex-col overflow-hidden lg:sticky lg:top-0 lg:h-svh">
            <header className="flex h-16 shrink-0 items-center justify-between px-5 sm:px-8 lg:h-20 lg:px-12">
                <Link
                    href="/"
                    className="flex min-h-11 items-center rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
                >
                    <Logo className="h-7 w-auto lg:h-8" />
                </Link>

                <ThemeToggle className="lg:hidden" />
            </header>

            <div className="px-12 pt-[7vh] max-lg:hidden">
                <p className="max-w-[9em] font-display text-[clamp(2.5rem,1.4rem+4.2vw,5.25rem)] leading-[0.96] font-bold tracking-tight text-balance">
                    {words}
                </p>
                <p className="mt-5 max-w-md text-lg text-pretty text-muted-foreground">
                    {text}
                </p>
            </div>

            {/* The fan is as large as the free space, also in a low window. */}
            <div className="@container-size mx-6 mt-8 mb-12 flex min-h-0 flex-1 items-end justify-center max-lg:hidden">
                <Fan
                    leaves={leaves}
                    problem={problem}
                    className="[--leaf:min(27cqw,29cqh)]"
                />
            </div>
        </div>
    );
}
