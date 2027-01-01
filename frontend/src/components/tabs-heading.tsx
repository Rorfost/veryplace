"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { PageHeading } from "@/components/page-heading";

type TabsHeadingProps = {
    title: string;
    /** What the tabs have in common, for screen readers. */
    label: string;
    tabs: { address: string; name: string }[];
};

/** The heading of pages that belong together, with a link to each of them. */
export function TabsHeading({ title, label, tabs }: TabsHeadingProps) {
    const pathname = usePathname();

    return (
        <>
            <PageHeading>{title}</PageHeading>

            <nav
                aria-label={label}
                className="mt-5 mb-6 flex max-w-5xl gap-6 border-b"
            >
                {tabs.map(({ address, name }) => (
                    <Link
                        key={address}
                        href={address}
                        aria-current={address === pathname ? "page" : undefined}
                        className="-mb-px flex min-h-control items-center rounded-t-sm border-b-2 border-transparent font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-current:border-primary aria-current:text-foreground"
                    >
                        {name}
                    </Link>
                ))}
            </nav>
        </>
    );
}
