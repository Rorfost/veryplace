import { cn } from "cn";
import { toWords } from "@/components/found-text";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { LoadingIndicator } from "@/components/ui/spinner";
import { countOf } from "@/lib/count-of";
import { FoundItemRow } from "./found-item-row";
import { type FoundItem, type SearchFilter, useSearch } from "./queries";

type SearchResultsProps = {
    /** What the user looks for. Empty before the search. */
    words: string;
    filter: SearchFilter;
    /** Takes the filter away. */
    onShowAll: () => void;
    onClear: () => void;
};

export function SearchResults({
    words,
    filter,
    onShowAll,
    onClear,
}: SearchResultsProps) {
    const results = useSearch(words, filter);
    const isFiltered = Boolean(
        filter.kind || filter.period || filter.collectionId,
    );
    const pages = results.data?.pages ?? [];
    // Collections first, because each of them leads to many things.
    const items = [
        ...(pages[0]?.collections ?? []),
        ...pages.flatMap((page) => page.items),
    ];

    if (!words) {
        return (
            <p className="max-w-prose text-lg text-pretty text-muted-foreground">
                Find your collections, notes, tasks, bookmarks, links and texts
                by any word in them, and your files and secrets by their name.
            </p>
        );
    }

    if (results.isPending) {
        return <LoadingIndicator>Searching…</LoadingIndicator>;
    }

    if (results.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not search"
                message={results.error.message}
                loading={results.isFetching}
                onTryAgain={() => results.refetch()}
            />
        );
    }

    const shared = pages[0]?.shared ?? [];

    if (items.length === 0 && shared.length === 0) {
        return (
            <NothingHere
                text={
                    isFiltered
                        ? `Nothing found here for “${words}”.`
                        : `Nothing found for “${words}”.`
                }
                action={isFiltered ? "Search in everything" : "Clear search"}
                onAction={isFiltered ? onShowAll : onClear}
            />
        );
    }

    const count = countOf(items.length, "result");

    const toRow = (item: FoundItem) => (
        <FoundItemRow
            key={item.id}
            item={item}
            words={toWords(words)}
            now={results.dataUpdatedAt}
        />
    );

    return (
        <div
            aria-busy={results.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                results.isPlaceholderData && "opacity-60",
            )}
        >
            {items.length > 0 && (
                <>
                    <ul>{items.map(toRow)}</ul>

                    <ListEnd
                        className="mt-4"
                        query={results}
                        shown={`${count} shown`}
                        problem="We could not load more results"
                        more="Show more"
                    >
                        {!results.hasNextPage && count}
                    </ListEnd>
                </>
            )}

            {shared.length > 0 && (
                <section
                    className={cn(items.length > 0 && "mt-8 border-t pt-5")}
                >
                    <h2 className="font-semibold">Shared with you</h2>
                    <ul>{shared.map(toRow)}</ul>
                </section>
            )}
        </div>
    );
}
