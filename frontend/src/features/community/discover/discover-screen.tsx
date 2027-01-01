"use client";

import { useEffect, useState } from "react";
import { PageHeading } from "@/components/page-heading";
import { ChoiceGroup } from "@/components/ui/choice-group";
import { SearchInput } from "@/components/ui/search-input";
import { useWantedTap } from "@/features/wanted-tap/use-wanted-tap";
import { useSettled } from "@/lib/use-settled";
import type { DiscoverTab } from "../queries";
import { openDiscover, useDiscoverFilter } from "./discover-filter";
import { DiscoverResults } from "./discover-results";

const WAIT_AFTER_LAST_LETTER = 300;

const tabs: { value: DiscoverTab; label: string }[] = [
    { value: "NEWEST", label: "New" },
    { value: "POPULAR", label: "Popular" },
];

const tabsOfUsers: typeof tabs = [
    ...tabs,
    { value: "FOLLOWED", label: "Following" },
];

/** What people share with everybody. It works with and without a login. */
export function DiscoverScreen({ isLoggedIn }: { isLoggedIn: boolean }) {
    const { tab, search } = useDiscoverFilter();
    const [typed, setTyped] = useState(search);
    const words = useSettled(typed.trim(), WAIT_AFTER_LAST_LETTER);
    const shownTab = !isLoggedIn && tab === "FOLLOWED" ? "NEWEST" : tab;

    useWantedTap(isLoggedIn);

    useEffect(() => {
        if (words !== search) {
            openDiscover({ tab, search: words });
        }
        // Only after typing. The address can also change by itself, and then it is right.
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [words]);

    return (
        <div className="@container w-full max-w-5xl">
            <PageHeading>Discover</PageHeading>

            <div className="mt-5 flex flex-wrap items-center gap-x-6 gap-y-3">
                <search className="min-w-60 flex-1 @2xl:max-w-md">
                    <SearchInput
                        label="Search public collections and people"
                        placeholder="Search collections or @username"
                        enterKeyHint="search"
                        maxLength={100}
                        value={typed}
                        onChange={({ target }) => setTyped(target.value)}
                    />
                </search>

                {/* A search looks in all of them. */}
                {!words && (
                    <ChoiceGroup
                        look="quiet"
                        aria-label="What to show"
                        options={isLoggedIn ? tabsOfUsers : tabs}
                        value={shownTab}
                        onValueChange={(tab) => openDiscover({ tab, search })}
                    />
                )}
            </div>

            <section aria-label="Public collections" className="mt-7">
                <DiscoverResults
                    tab={words ? "NEWEST" : shownTab}
                    search={words}
                    isLoggedIn={isLoggedIn}
                    onClear={() => setTyped("")}
                />
            </section>
        </div>
    );
}
