import { cn } from "cn";
import { ListEnd } from "@/components/list-end";
import { LoadingProblem } from "@/components/loading-problem";
import { NothingHere } from "@/components/nothing-here";
import { LoadingIndicator } from "@/components/ui/spinner";
import {
    type GroupFilter,
    openGroupFilter,
} from "@/features/groups/group-filter";
import { useGroups } from "@/features/groups/group-queries";
import { SeveralToCollection } from "@/features/collections/existing-things-dialog";
import { NoItemsYet } from "@/features/sharing/owner/no-items-yet";
import { countOf } from "@/lib/count-of";
import { BookmarkRow } from "./bookmark-row";
import { type Bookmark, useBookmarks } from "./queries";

type BookmarkListProps = {
    filter: GroupFilter;
    onEdit: (bookmark: Bookmark) => void;
};

/** The bookmarks of the user, the newest ones first. */
export function BookmarkList({ filter, onEdit }: BookmarkListProps) {
    const bookmarks = useBookmarks(filter);
    const folders = useGroups("bookmarkFolder");
    const tags = useGroups("tag");
    const items = bookmarks.data?.pages.flatMap((page) => page.items) ?? [];

    if (bookmarks.isPending) {
        return <LoadingIndicator>Loading your bookmarks…</LoadingIndicator>;
    }

    if (bookmarks.isLoadingError) {
        return (
            <LoadingProblem
                title="We could not load your bookmarks"
                message={bookmarks.error.message}
                loading={bookmarks.isFetching}
                onTryAgain={() => bookmarks.refetch()}
            />
        );
    }

    if (items.length === 0 && (filter.folderId || filter.tagId)) {
        return (
            <div className="-mx-3">
                <NothingHere
                    text="No bookmarks here yet. A new bookmark goes here by itself."
                    action="Show all bookmarks"
                    onAction={() => openGroupFilter({})}
                />
            </div>
        );
    }

    if (items.length === 0) {
        return (
            <NoItemsYet text="Your bookmarks will be here. Paste the address of a website that you want to find again." />
        );
    }

    const count = countOf(items.length, "bookmark");

    return (
        <div
            aria-busy={bookmarks.isPlaceholderData}
            className={cn(
                "transition-opacity duration-150 motion-reduce:transition-none",
                bookmarks.isPlaceholderData && "opacity-60",
            )}
        >
            <SeveralToCollection kind="BOOKMARK" />
            <ul className="-mx-3 flex flex-col gap-0.5">
                {items.map((bookmark) => (
                    <BookmarkRow
                        key={bookmark.id}
                        bookmark={bookmark}
                        // In a chosen folder, every row would say the same.
                        folder={
                            filter.folderId
                                ? undefined
                                : folders.data?.find(
                                      ({ id }) => id === bookmark.folderId,
                                  )
                        }
                        tags={tags.data?.filter(({ id }) =>
                            bookmark.tagIds.includes(id),
                        )}
                        now={bookmarks.dataUpdatedAt}
                        onEdit={() => onEdit(bookmark)}
                    />
                ))}
            </ul>

            <ListEnd
                className="mt-5"
                query={bookmarks}
                shown={`${count} shown`}
                problem="We could not load the older bookmarks"
            >
                {bookmarks.hasNextPage ? `${count} shown` : count}
            </ListEnd>
        </div>
    );
}
