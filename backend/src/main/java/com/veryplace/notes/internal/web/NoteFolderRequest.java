package com.veryplace.notes.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The same for a new folder and for a new name. */
record NoteFolderRequest(
        @NotBlank @Size(max = 60, message = "must have at most 60 characters")
        String name) {

    NoteFolderRequest {
        name = UserInput.onOneLine(name);
    }
}
