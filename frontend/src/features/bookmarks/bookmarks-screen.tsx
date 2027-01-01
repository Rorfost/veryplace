"use client";

import { PageHeading } from "@/components/page-heading";
import { ButtonLink } from "@/components/ui/button-link";
import { useGroupFilter } from "@/features/groups/group-filter";
import { GroupFilters } from "@/features/groups/group-filters";
import { BookmarkList } from "./bookmark-list";
import { SaveBookmark } from "./save-bookmark";
import { useEditBookmark } from "./use-edit-bookmark";

/** All bookmarks of the user. A click opens the website, and everything else is in a menu. */
export function BookmarksScreen() {
    const filter = useGroupFilter();
    const { edit, dialog } = useEditBookmark();

    return (
        <div className="@container max-w-4xl">
            <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-2">
                <PageHeading>Bookmarks</PageHeading>
                <div className="-mr-2.5 flex flex-wrap max-sm:-ml-2.5">
                    <ButtonLink href="/save" variant="ghost" size="sm">
                        Save from anywhere
                    </ButtonLink>
                    <ButtonLink href="/import" variant="ghost" size="sm">
                        Import
                    </ButtonLink>
                </div>
            </div>

            <SaveBookmark filter={filter} onEdit={edit} />
            <GroupFilters filter={filter} className="mt-6 mb-4 @lg:flex" />
            <BookmarkList filter={filter} onEdit={edit} />

            {dialog}
        </div>
    );
}
