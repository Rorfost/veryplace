import { useId } from "react";

type PageSectionProps = {
    /** For a link to this part, such as "/settings#password". */
    id?: string;
    title: string;
    help: React.ReactNode;
    /** To give the focus to the heading when the button that had it is gone. */
    headingRef?: React.Ref<HTMLHeadingElement>;
    children: React.ReactNode;
};

/** One part of a long page, with its name and a short text. On a wide page, the name is on the left. */
export function PageSection({
    id,
    title,
    help,
    headingRef,
    children,
}: PageSectionProps) {
    const headingId = useId();

    return (
        <section
            id={id}
            aria-labelledby={headingId}
            className="max-w-5xl scroll-mt-8 border-t pt-8 @4xl:grid @4xl:grid-cols-[17rem_minmax(0,1fr)] @4xl:gap-x-14"
        >
            <div>
                <h2
                    ref={headingRef}
                    id={headingId}
                    tabIndex={headingRef ? -1 : undefined}
                    className="w-fit rounded-sm font-display text-xl font-bold tracking-tight outline-offset-4 outline-ring focus-visible:outline-2"
                >
                    {title}
                </h2>

                <p className="mt-1.5 max-w-prose text-pretty text-muted-foreground">
                    {help}
                </p>
            </div>

            <div className="mt-6 min-w-0 @4xl:mt-0">{children}</div>
        </section>
    );
}
