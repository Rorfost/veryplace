"use client";

import { useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { SearchInput } from "@/components/ui/search-input";
import { countOf } from "@/lib/count-of";
import { findOperations, type ShortOperation } from "./find-operations";
import { MethodMark } from "./method-mark";

/** More than this does not help anybody. */
const MOST_RESULTS = 60;

type OperationSearchProps = {
    operations: ShortOperation[];
    /** What the page shows while nobody searches. */
    children: React.ReactNode;
};

/** Searches all addresses. "?find=" comes from X-ray, which leads from a real request to its guide. */
export function OperationSearch({
    operations,
    children,
}: OperationSearchProps) {
    const [search, setSearch] = useState(useSearchParams().get("find") ?? "");
    const found = findOperations(operations, search);
    const isSearching = search.trim() !== "";

    return (
        <>
            <div className="max-w-2xl">
                <SearchInput
                    label="Search all addresses"
                    placeholder="A word or an address, such as /notes"
                    value={search}
                    onChange={({ target }) => setSearch(target.value)}
                />
            </div>

            <p role="status" className="mt-3 text-muted-foreground">
                {isSearching
                    ? found.length === 0
                        ? "No address fits. Try one word, such as “link”."
                        : countOf(found.length, "address", "addresses")
                    : countOf(operations.length, "address", "addresses")}
            </p>

            {isSearching ? (
                <ul className="mt-3 max-w-3xl">
                    {found.slice(0, MOST_RESULTS).map((operation) => (
                        <li key={operation.id} className="not-last:border-b">
                            <Link
                                href={`/developers/api/${operation.chapter}#${operation.id}`}
                                className="flex items-start gap-4 rounded-sm py-3 hover:bg-muted focus-visible:outline-2 focus-visible:outline-ring"
                            >
                                <MethodMark method={operation.method} />
                                <span className="min-w-0">
                                    <span className="block font-semibold">
                                        {operation.summary}
                                    </span>
                                    <code
                                        translate="no"
                                        className="font-mono text-sm wrap-anywhere text-muted-foreground"
                                    >
                                        {operation.path}
                                    </code>
                                </span>
                            </Link>
                        </li>
                    ))}
                </ul>
            ) : (
                children
            )}
        </>
    );
}
