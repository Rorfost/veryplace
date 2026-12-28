package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.persistence.NoteFolderEntity;
import java.util.UUID;

record NoteFolderResponse(UUID id, String name) {

    static NoteFolderResponse from(NoteFolderEntity folder) {
        return new NoteFolderResponse(folder.getId(), folder.getName());
    }
}
