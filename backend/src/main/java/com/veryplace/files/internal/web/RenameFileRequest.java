package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.FileNames;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The name comes together with its ending, such as "photo.jpg". */
record RenameFileRequest(
        @NotBlank
        @Size(max = FileNames.MAX_LENGTH, message = "must have at most 255 characters")
        // On a computer, these two mean a folder.
        @Pattern(regexp = "[^/\\\\]*", message = "must not contain / or \\")
        String name) {

    RenameFileRequest {
        name = FileNames.clean(name);
    }
}
