import { Suspense, use } from "react";
import Link from "next/link";
import { cn } from "cn";
import { JumpLink } from "@/components/jump-link";
import { Logo } from "@/components/logo";
import { chapters } from "./chapters";
import { pageWidth } from "./page-width";
import { Reveal } from "./reveal";

const SOURCE_CODE = "https://github.com/Rorfost/veryplace";

const linkClasses =
    "flex min-h-9 items-center rounded-sm text-muted-foreground underline-offset-4 hover:text-foreground hover:underline focus-visible:outline-2 focus-visible:outline-ring pointer-coarse:min-h-10";

const makerClasses =
    "rounded-sm font-semibold text-foreground underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-ring";

export function HomeFooter({
    isGuestSharingOn,
}: {
    isGuestSharingOn: Promise<boolean>;
}) {
    return (
        <footer data-field="brand">
            <div className={cn(pageWidth, "pb-10")}>
                {/* The groups share the whole width, and the last one ends at the edge of the page. */}
                <div className="grid grid-cols-2 gap-x-6 gap-y-9 border-t pt-10 sm:grid-cols-4 xl:flex xl:justify-between xl:gap-x-10">
                    <div className="col-span-full max-w-80">
                        <p className="max-w-[9em] font-display text-3xl font-bold tracking-tight text-balance">
                            The very place for everything.
                        </p>
                        <p className="mt-4 text-pretty text-muted-foreground">
                            Notes, tasks, files and websites about one topic,
                            together in one collection.
                        </p>
                    </div>

                    <FooterLinks title="Product">
                        {chapters.map(({ id, label }) => (
                            <li key={id}>
                                <JumpLink to={id} className={linkClasses}>
                                    {label}
                                </JumpLink>
                            </li>
                        ))}
                    </FooterLinks>

                    <FooterLinks title="Start">
                        <li>
                            <Link href="/signup" className={linkClasses}>
                                Get started
                            </Link>
                        </li>
                        <li>
                            <Link href="/login" className={linkClasses}>
                                Log in
                            </Link>
                        </li>
                        <li>
                            <Link
                                href="/download"
                                prefetch={false}
                                className={linkClasses}
                            >
                                Download the app
                            </Link>
                        </li>
                        <li>
                            <Link
                                href="/discover"
                                prefetch={false}
                                className={linkClasses}
                            >
                                Discover
                            </Link>
                        </li>
                        <Suspense>
                            <GuestSharingLink
                                isGuestSharingOn={isGuestSharingOn}
                            />
                        </Suspense>
                    </FooterLinks>

                    <FooterLinks title="Developers">
                        <li>
                            <Link href="/developers" className={linkClasses}>
                                For developers
                            </Link>
                        </li>
                        <li>
                            <a href={SOURCE_CODE} className={linkClasses}>
                                Source code
                            </a>
                        </li>
                    </FooterLinks>

                    <FooterLinks title="Safety">
                        <li>
                            <Link href="/privacy" className={linkClasses}>
                                Privacy policy
                            </Link>
                        </li>
                        <li>
                            <Link href="/terms" className={linkClasses}>
                                Terms
                            </Link>
                        </li>
                        <li>
                            <Link href="/report" className={linkClasses}>
                                Report a link
                            </Link>
                        </li>
                    </FooterLinks>
                </div>

                {/* As wide as the page. Its leaves open when the visitor arrives here. */}
                <Reveal className="mt-16 lg:mt-20">
                    <Logo className="w-full" />
                </Reveal>

                <div className="mt-10 flex flex-wrap justify-between gap-x-8 gap-y-2 text-muted-foreground max-sm:flex-col lg:mt-14">
                    <p>Copyright © 2026 VeryPlace</p>
                    <p>
                        Made by{" "}
                        <a
                            href="https://rajpatel7807.netlify.app"
                            className={makerClasses}
                        >
                            Raj Patel
                        </a>{" "}
                        |{" "}
                        <a
                            href="https://rorfost.pages.dev"
                            className={makerClasses}
                        >
                            Rorfost
                        </a>
                    </p>
                    <p>Open source, under the AGPL-3.0 license</p>
                </div>
            </div>
        </footer>
    );
}

function GuestSharingLink({
    isGuestSharingOn,
}: {
    isGuestSharingOn: Promise<boolean>;
}) {
    if (!use(isGuestSharingOn)) {
        return null;
    }

    return (
        <li>
            <Link href="/share" className={linkClasses}>
                Share without an account
            </Link>
        </li>
    );
}

function FooterLinks({
    title,
    children,
}: {
    title: string;
    children: React.ReactNode;
}) {
    return (
        <nav aria-label={title}>
            <p className="mb-2 font-semibold">{title}</p>
            <ul>{children}</ul>
        </nav>
    );
}
