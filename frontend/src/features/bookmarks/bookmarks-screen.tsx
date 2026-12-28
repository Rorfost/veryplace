"use client";

import { PageHeading } from "@/components/page-heading";
import { useGroupFilter } from "@/features/groups/group-filter";
import { GroupFilters } from "@/features/groups/group-filters";
import { BookmarkList } from "./bookmark-list";
import { SaveBookmark } from "./save-bookmark";
import { useEditBookmark } from "./use-edit-bookmark";

/** All bookmarks of the user. A click opens the website, and everything else is in a menu. */
export function BookmarksScreen() {
    const filter = useGroupFilter("bookmarkFolder");
    const { edit, dialog } = useEditBookmark();

    return (
        <div className="@container max-w-3xl">
            <PageHeading>Bookmarks</PageHeading>

            <SaveBookmark filter={filter} onEdit={edit} />
            <GroupFilters
                folders="bookmarkFolder"
                filter={filter}
                className="mt-6 mb-4 @lg:flex"
            />
            <BookmarkList filter={filter} onEdit={edit} />

            {dialog}
        </div>
    );
}
