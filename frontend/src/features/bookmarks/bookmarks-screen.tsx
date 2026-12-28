"use client";

import { useState } from "react";
import { PageHeading } from "@/components/page-heading";
import { useGroupFilter } from "@/features/groups/group-filter";
import { GroupFilters } from "@/features/groups/group-filters";
import { BookmarkList } from "./bookmark-list";
import { EditBookmarkDialog } from "./edit-bookmark-dialog";
import type { Bookmark } from "./queries";
import { SaveBookmark } from "./save-bookmark";

/** All bookmarks of the user. A click opens the website, and everything else is in a menu. */
export function BookmarksScreen() {
    const filter = useGroupFilter("bookmarkFolder");
    const [edited, setEdited] = useState<Bookmark>();
    const [isEditing, setIsEditing] = useState(false);

    function edit(bookmark: Bookmark) {
        setEdited(bookmark);
        setIsEditing(true);
    }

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

            {/* It stays here after closing, so it can fade out. */}
            {edited && (
                <EditBookmarkDialog
                    bookmark={edited}
                    isOpen={isEditing}
                    onClose={() => setIsEditing(false)}
                />
            )}
        </div>
    );
}
