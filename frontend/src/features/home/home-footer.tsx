import Link from "next/link";
import { Logo } from "@/components/logo";
import { chapters } from "./chapters";

const SOURCE_CODE = "https://github.com/Rorfost/veryplace";

const linkClasses =
    "flex min-h-9 items-center rounded-sm text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring pointer-coarse:min-h-11";

export function HomeFooter() {
    return (
        <footer className="px-5 pt-[clamp(3rem,5cqw,5.5rem)] pb-9 sm:px-6 lg:px-10">
            <div className="mb-[clamp(3rem,6cqw,6.25rem)] flex flex-wrap gap-x-14 gap-y-7 sm:gap-x-22">
                <p className="mr-auto max-w-[17em] font-display text-xl font-bold tracking-tight text-balance max-sm:w-full">
                    The very place for everything.
                </p>

                <FooterLinks title="Product">
                    {chapters.map(({ id, label }) => (
                        <li key={id}>
                            <a href={`#${id}`} className={linkClasses}>
                                {label}
                            </a>
                        </li>
                    ))}
                </FooterLinks>

                <FooterLinks title="Account">
                    <li>
                        <Link href="/login" className={linkClasses}>
                            Log in
                        </Link>
                    </li>
                    <li>
                        <Link href="/signup" className={linkClasses}>
                            Create your account
                        </Link>
                    </li>
                </FooterLinks>

                <FooterLinks title="Project">
                    <li>
                        <a href={SOURCE_CODE} className={linkClasses}>
                            Source code
                        </a>
                    </li>
                </FooterLinks>
            </div>

            <Logo className="w-full" />

            <div className="mt-7 flex flex-wrap justify-between gap-4 text-sm text-muted-foreground">
                <p>© 2026 VeryPlace</p>
                <p>Open source, under the AGPL-3.0 license</p>
            </div>
        </footer>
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
