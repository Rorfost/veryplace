import Link from "next/link";
import { ArrowLeftIcon } from "lucide-react";

type BackLinkProps = {
    href: string;
    /** The name of the page above this one. */
    children: string;
};

/** Above the name of a page that is inside another page. */
export function BackLink({ href, children }: BackLinkProps) {
    return (
        <Link
            href={href}
            className="mb-2 flex min-h-control w-fit items-center gap-2 rounded-sm font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
        >
            <ArrowLeftIcon aria-hidden="true" className="size-5" />
            {children}
        </Link>
    );
}
