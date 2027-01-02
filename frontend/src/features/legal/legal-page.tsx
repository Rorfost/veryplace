import { JumpLink } from "@/components/jump-link";
import { MainHeading } from "@/components/main-heading";
import { PublicHeader } from "@/components/public-header";
import { SkipLink } from "@/components/skip-link";

type LegalPageProps = {
    title: string;
    /** Such as "28 December 2026". Change it together with the text. */
    changedOn: string;
    /** The most important points, for people who read nothing else. */
    summary: string[];
    parts: { id: string; title: string; content: React.ReactNode }[];
};

/** A long text with rules, such as the privacy policy. */
export function LegalPage({
    title,
    changedOn,
    summary,
    parts,
}: LegalPageProps) {
    return (
        <>
            <SkipLink />
            <div className="mx-auto w-full max-w-6xl">
                <PublicHeader />
            </div>

            {/* SkipLink moves the focus to here. */}
            <main
                id="page"
                tabIndex={-1}
                className="mx-auto w-full max-w-6xl px-5 pt-8 pb-24 outline-none sm:px-8 lg:px-12 lg:pt-14"
            >
                <MainHeading className="text-5xl">{title}</MainHeading>
                <p className="mt-4 text-muted-foreground">
                    Last changed on {changedOn}
                </p>

                <section
                    aria-labelledby="summary"
                    className="mt-10 max-w-3xl rounded-xl border bg-card p-5 sm:p-8"
                >
                    <h2
                        id="summary"
                        className="font-display text-xl font-bold tracking-tight"
                    >
                        In short
                    </h2>
                    <Points className="mt-3">
                        {summary.map((point) => (
                            <li key={point}>{point}</li>
                        ))}
                    </Points>
                </section>

                <div className="mt-14 gap-x-16 lg:grid lg:grid-cols-[15rem_minmax(0,1fr)]">
                    <nav
                        aria-label="On this page"
                        className="lg:sticky lg:top-8 lg:self-start"
                    >
                        <ol className="flex flex-col">
                            {parts.map((part) => (
                                <li key={part.id}>
                                    <JumpLink
                                        to={part.id}
                                        className="flex min-h-9 items-center rounded-sm text-muted-foreground underline-offset-4 hover:text-foreground hover:underline focus-visible:outline-2 focus-visible:outline-ring pointer-coarse:min-h-control"
                                    >
                                        {part.title}
                                    </JumpLink>
                                </li>
                            ))}
                        </ol>
                    </nav>

                    <div className="mt-12 flex max-w-3xl min-w-0 flex-col gap-12 lg:mt-0">
                        {parts.map((part) => (
                            <section
                                key={part.id}
                                id={part.id}
                                aria-labelledby={`${part.id}-title`}
                                className="scroll-mt-8 border-t pt-8"
                            >
                                <h2
                                    id={`${part.id}-title`}
                                    className="font-display text-2xl font-bold tracking-tight text-balance"
                                >
                                    {part.title}
                                </h2>
                                <div className="mt-4 flex flex-col gap-4 text-pretty wrap-anywhere">
                                    {part.content}
                                </div>
                            </section>
                        ))}
                    </div>
                </div>
            </main>
        </>
    );
}

/** A list of short points. */
export function Points({
    className = "",
    children,
}: {
    className?: string;
    children: React.ReactNode;
}) {
    return (
        <ul
            className={`flex list-disc flex-col gap-2 pl-5 marker:text-muted-foreground ${className}`}
        >
            {children}
        </ul>
    );
}

/** Rows with a name on the left and what belongs to it on the right. */
export function Facts({ rows }: { rows: [name: string, text: string][] }) {
    return (
        <dl className="border-b">
            {rows.map(([name, text]) => (
                <div
                    key={name}
                    className="gap-x-8 border-t py-3 sm:grid sm:grid-cols-[13rem_minmax(0,1fr)]"
                >
                    <dt className="font-medium">{name}</dt>
                    <dd className="text-muted-foreground">{text}</dd>
                </div>
            ))}
        </dl>
    );
}
