package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NoteFolderNameTakenException extends ApiException {

    NoteFolderNameTakenException() {
        super(
                HttpStatus.CONFLICT,
                "NOTE_FOLDER_NAME_TAKEN",
                "You already have a folder with this name. Choose another one.");
    }
}
