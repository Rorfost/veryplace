import { cn } from "cn";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { ButtonLink } from "@/components/ui/button-link";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { type DiscoverTab, usePublicCollections } from "../queries";
import { CARD_GRID, cardCover, CollectionCard } from "./collection-card";

type DiscoverResultsProps = {
    tab: DiscoverTab;
    search: string;
    isLoggedIn: boolean;
    onClear: () => void;
};

export function DiscoverResults({
    tab,
    search,
    isLoggedIn,
    onClear,
}: DiscoverResultsProps) {
    const found = usePublicCollections({ tab, search });
    const collections =
        found.data?.pages.flatMap((page) => page.collections) ?? [];

    if (found.isPending) {
        return <LoadingCards />;
    }

    if (found.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load public collections"
                message={found.error.message}
                loading={found.isFetching}
                onTryAgain={() => found.refetch()}
            />
        );
    }

    if (collections.length === 0 && !found.hasNextPage) {
        return search ? (
            <NothingHere
                text={`Nothing found for “${search}”.`}
                action="Clear search"
                onAction={onClear}
            />
        ) : (
            <NothingYet tab={tab} isLoggedIn={isLoggedIn} />
        );
    }

    const count = countOf(collections.length, "collection");

    return (
        <div
            aria-busy={found.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                found.isPlaceholderData && "opacity-60",
            )}
        >
            <ul className={CARD_GRID}>
                {collections.map((collection) => (
                    <CollectionCard
                        key={collection.id}
                        collection={collection}
                        isLoggedIn={isLoggedIn}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-8"
                query={found}
                shown={`${count} shown`}
                problem="We could not load more"
                more="Show more"
            >
                {null}
            </ListEnd>
        </div>
    );
}

function NothingYet({
    tab,
    isLoggedIn,
}: Pick<DiscoverResultsProps, "tab" | "isLoggedIn">) {
    if (tab === "FOLLOWED") {
        return (
            <NoItemsYet text="Follow people on their profile. What they publish then comes here." />
        );
    }

    return (
        <NoItemsYet
            text="Nobody published a collection yet. Be the first one: open a collection, choose “Share”, and put it on Discover."
            action={
                <ButtonLink href={isLoggedIn ? "/collections" : "/signup"}>
                    {isLoggedIn ? "Open your collections" : "Get started"}
                </ButtonLink>
            }
        />
    );
}

/** Keeps the space of the first cards, so the page does not jump. */
function LoadingCards() {
    return (
        <div role="status">
            <span className="sr-only">Loading public collections…</span>
            <div aria-hidden="true" className={CARD_GRID}>
                {Array.from({ length: 6 }, (_, index) => (
                    <div key={index}>
                        <div className={cardCover} />
                        <div className="mt-3 h-4 w-3/4 rounded-sm bg-muted" />
                        <div className="mt-3 h-4 w-1/3 rounded-sm bg-muted" />
                    </div>
                ))}
            </div>
        </div>
    );
}
