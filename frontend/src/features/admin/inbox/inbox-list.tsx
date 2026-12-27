import type {
    InfiniteData,
    UseInfiniteQueryResult,
} from "@tanstack/react-query";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { LoadingIndicator } from "@/components/ui/spinner";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import type { ApiError } from "@/lib/api-client";
import { countOf } from "@/lib/count-of";

type InboxListProps<Item> = {
    query: UseInfiniteQueryResult<InfiniteData<{ items: Item[] }>, ApiError>;
    /** One thing in the list, such as "report". */
    thing: string;
    /** In place of an empty list. */
    emptyText: string;
    /** One row. "now" is when the list arrived, in milliseconds. */
    children: (item: Item, now: number) => React.ReactNode;
};

/** What people sent us, with every state of a list that comes in pages. */
export function InboxList<Item>({
    query,
    thing,
    emptyText,
    children,
}: InboxListProps<Item>) {
    if (query.isPending) {
        return <LoadingIndicator>Loading the {thing}s…</LoadingIndicator>;
    }

    if (query.isLoadingError) {
        return (
            <LoadingProblem
                title={`We could not load the ${thing}s`}
                message={query.error.message}
                loading={query.isFetching}
                onTryAgain={() => query.refetch()}
            />
        );
    }

    const items = query.data.pages.flatMap((page) => page.items);

    if (items.length === 0) {
        return <NoItemsYet text={emptyText} />;
    }

    return (
        <div className="flex flex-col gap-4">
            <ul>{items.map((item) => children(item, query.dataUpdatedAt))}</ul>

            <ListEnd
                query={query}
                shown={`${countOf(items.length, thing)} shown`}
                problem={`We could not load the older ${thing}s`}
            >
                {!query.hasNextPage &&
                    query.data.pages.length > 1 &&
                    "That is everything."}
            </ListEnd>
        </div>
    );
}
