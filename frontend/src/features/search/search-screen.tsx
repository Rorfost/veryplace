"use client";

import { useEffect, useState } from "react";
import { PageHeading } from "@/components/page-heading";
import { SearchInput } from "@/components/ui/search-input";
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
            openGroupFilter({ collectionId }, { replace: true });
        }
    }

    // Next.js keeps the page in memory, so this also runs when the user comes back.
    useEffect(focusSearchOnOpen, []);

    return (
        <div className="@container max-w-3xl">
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
                    className="h-13 rounded-xl pl-11"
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
            </section>
        </div>
    );
}
