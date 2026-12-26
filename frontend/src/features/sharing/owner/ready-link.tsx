import { useId } from "react";
import { CopyButton } from "@/components/ui/copy-button";
import { withoutScheme } from "@/lib/short-address";

type ReadyLinkProps = {
    /** Such as "Your short link is ready". */
    title: string;
    /** What goes to the clipboard. */
    url: string;
    /** What the page shows, when it is not the same as "url". */
    shownUrl?: string;
    /** What the user should know now. */
    text: React.ReactNode;
    /** The buttons after "Copy link". */
    children?: React.ReactNode;
};

/**
 * Right after the user shared something, in place of the form. The focus is on "Copy link", because
 * this is what almost everyone does next.
 */
export function ReadyLink({
    title,
    url,
    shownUrl = withoutScheme(url),
    text,
    children,
}: ReadyLinkProps) {
    const titleId = useId();

    return (
        <section
            // A screen reader says the title when the focus comes to the button.
            aria-labelledby={titleId}
            className="flex flex-col gap-5 motion-safe:animate-appear"
        >
            <div className="flex flex-col gap-1.5">
                <h2 id={titleId} className="font-medium text-success">
                    {title}
                </h2>

                <p className="font-display text-2xl font-bold tracking-tight wrap-anywhere sm:text-3xl">
                    {shownUrl}
                </p>

                <div className="max-w-prose text-pretty text-muted-foreground">
                    {text}
                </div>
            </div>

            <div className="flex flex-wrap gap-3">
                <CopyButton text={url} label="Copy link" autoFocus />
                {children}
            </div>
        </section>
    );
}
