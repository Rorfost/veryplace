package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.persistence.NoteFolder;
import java.util.List;

/** All folders at once, because nobody has many. */
record NoteFoldersResponse(List<NoteFolderPreviewResponse> items) {

    static NoteFoldersResponse from(List<NoteFolder> folders) {
        return new NoteFoldersResponse(
                folders.stream().map(NoteFolderPreviewResponse::from).toList());
    }
}
