"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { PageHeading } from "@/components/page-heading";

const lists = [
    { address: "/admin/reports", name: "Reported links" },
    { address: "/admin/reports/feedback", name: "Feedback" },
];

/** Above both lists of what people sent us. */
export function InboxHeading() {
    const pathname = usePathname();

    return (
        <>
            <PageHeading>Reports</PageHeading>

            <nav
                aria-label="What people sent us"
                className="mt-5 mb-6 flex max-w-3xl gap-6 border-b"
            >
                {lists.map(({ address, name }) => (
                    <Link
                        key={address}
                        href={address}
                        aria-current={address === pathname ? "page" : undefined}
                        className="-mb-px flex min-h-11 items-center rounded-t-sm border-b-2 border-transparent font-medium text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-ring aria-current:border-primary aria-current:text-foreground"
                    >
                        {name}
                    </Link>
                ))}
            </nav>
        </>
    );
}
