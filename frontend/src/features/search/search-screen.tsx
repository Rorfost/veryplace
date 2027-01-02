"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { CompassIcon } from "lucide-react";
import { PageHeading } from "@/components/page-heading";
import { SearchInput } from "@/components/ui/search-input";
import { discoverAddress } from "@/features/community/discover/discover-filter";
import {
    openGroupFilter,
    useChosenGroup,
} from "@/features/groups/group-filter";
import { useSettled } from "@/lib/use-settled";
import type { SearchFilter } from "./queries";
import { focusSearch, focusSearchOnOpen, SEARCH_BOX } from "./search-box";
import { SearchFilters } from "./search-filters";
import { SearchResults } from "./search-results";

const WAIT_AFTER_LAST_LETTER = 250;

/** Finds everything that the user has. */
export function SearchScreen() {
    // It is not in the address, because private words should not be in the history of the browser.
    const [typed, setTyped] = useState("");
    const [otherFilters, setOtherFilters] = useState<SearchFilter>({});
    // This one is, because the page of a collection has a link to the search in it.
    const collectionId = useChosenGroup("collection");
    const filter = { ...otherFilters, collectionId };
    const words = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);

    function changeFilter({ collectionId, ...others }: SearchFilter) {
        setOtherFilters(others);

        if (collectionId !== filter.collectionId) {
            openGroupFilter({ collectionId });
        }
    }

    // Next.js keeps the page in memory, so this also runs when the user comes back.
    useEffect(focusSearchOnOpen, []);

    return (
        <div className="@container max-w-5xl">
            <PageHeading>Search</PageHeading>

            <search className="mt-6 block">
                <SearchInput
                    id={SEARCH_BOX}
                    label="Search everything you have"
                    placeholder="Search everything"
                    enterKeyHint="search"
                    maxLength={100}
                    value={typed}
                    onChange={({ target }) => setTyped(target.value)}
                    className="h-field"
                />
                <div className="mt-3">
                    <SearchFilters filter={filter} onChange={changeFilter} />
                </div>
            </search>

            <section aria-label="Results" className="mt-6">
                <SearchResults
                    words={words}
                    filter={filter}
                    onShowAll={() => changeFilter({})}
                    onClear={() => {
                        setTyped("");
                        focusSearch();
                    }}
                />
                {words && (
                    <Link
                        href={discoverAddress(words)}
                        className="mt-6 flex min-h-control w-fit max-w-full items-center gap-2 rounded-sm font-medium text-link underline-offset-4 hover:underline focus-visible:outline-2 focus-visible:outline-ring"
                    >
                        <CompassIcon aria-hidden="true" className="size-4.5" />
                        <span className="truncate">
                            Look for “{words}” in public collections
                        </span>
                    </Link>
                )}
            </section>
        </div>
    );
}
