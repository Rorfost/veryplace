import { useState } from "react";
import { EditBookmarkDialog } from "./edit-bookmark-dialog";
import type { Bookmark } from "./queries";

/** For a page that can edit bookmarks. Put "dialog" somewhere on the page, and "edit" opens it. */
export function useEditBookmark() {
    const [edited, setEdited] = useState<Bookmark>();
    const [isEditing, setIsEditing] = useState(false);

    function edit(bookmark: Bookmark) {
        setEdited(bookmark);
        setIsEditing(true);
    }

    // It stays here after closing, so it can fade out.
    const dialog = edited && (
        <EditBookmarkDialog
            bookmark={edited}
            isOpen={isEditing}
            onClose={() => setIsEditing(false)}
        />
    );

    return { edit, dialog };
}
