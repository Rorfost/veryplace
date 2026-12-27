package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.persistence.NoteFolder;
import java.util.UUID;

/**
 * One folder in the list.
 *
 * @param notes how many notes are in the folder
 */
record NoteFolderPreviewResponse(UUID id, String name, long notes) {

    static NoteFolderPreviewResponse from(NoteFolder folder) {
        return new NoteFolderPreviewResponse(folder.id(), folder.name(), folder.notes());
    }
}
