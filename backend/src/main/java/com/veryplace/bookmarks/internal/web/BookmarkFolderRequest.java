package com.veryplace.bookmarks.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The same for a new folder and for a new name. */
record BookmarkFolderRequest(
        @NotBlank @Size(max = 60, message = "must have at most 60 characters")
        String name) {

    BookmarkFolderRequest {
        name = UserInput.onOneLine(name);
    }
}
