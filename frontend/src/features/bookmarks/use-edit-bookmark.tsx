import { useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { showProblem } from "@/components/show-problem";
import { api, type ApiError } from "@/lib/api-client";
import { withIds } from "@/lib/api-path";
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

    /** For a page that knows only a part of the bookmark, such as a collection. */
    const load = useMutation<Bookmark, ApiError, string>({
        mutationFn: (bookmarkId) =>
            api.get(withIds("/bookmarks/{bookmarkId}", { bookmarkId })),
        onSuccess: edit,
        onError: showProblem,
    });

    // It stays here after closing, so it can fade out.
    const dialog = edited && (
        <EditBookmarkDialog
            bookmark={edited}
            isOpen={isEditing}
            onClose={() => setIsEditing(false)}
        />
    );

    return { edit, editById: load.mutate, dialog };
}
