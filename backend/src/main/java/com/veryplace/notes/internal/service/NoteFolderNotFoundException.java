package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the folder of another user. */
public class NoteFolderNotFoundException extends ApiException {

    NoteFolderNotFoundException() {
        super(HttpStatus.NOT_FOUND, "NOTE_FOLDER_NOT_FOUND", "This folder does not exist. Maybe it was deleted.");
    }
}
