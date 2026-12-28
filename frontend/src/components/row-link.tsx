import Link from "next/link";

/** The click area is the whole row, so the row needs "relative". */
const look =
    "font-semibold wrap-anywhere outline-none after:absolute after:inset-0 after:rounded-lg focus-visible:after:outline-2 focus-visible:after:-outline-offset-2 focus-visible:after:outline-ring";

type RowLinkProps = {
    href: string;
    /** For a bookmark, which opens its website in a new tab. */
    isWebsite?: boolean;
    children: React.ReactNode;
};

/** The link of one row in a list. */
export function RowLink({ href, isWebsite = false, children }: RowLinkProps) {
    if (!isWebsite) {
        return (
            <Link href={href} className={look}>
                {children}
            </Link>
        );
    }

    return (
        <a
            href={href}
            target="_blank"
            // The website does not find out where the user comes from.
            rel="noreferrer"
            className={look}
        >
            {children}
            <span className="sr-only">(new tab)</span>
        </a>
    );
}
