package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.OpenedFile;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Sends a file in the same safe way to its owner and to visitors. */
final class FileContent {

    private FileContent() {}

    /** The browser saves the file and never shows it. So a file can never run as a page of VeryPlace. */
    static ResponseEntity<InputStreamResource> answer(OpenedFile file) {
        ContentDisposition saveAs = ContentDisposition.attachment()
                .filename(file.name(), StandardCharsets.UTF_8)
                .build();

        // Spring sends the content in small parts and closes it. When the storage breaks in the middle, only a closed
        // connection tells the browser that the rest never comes. Without it, the browser would wait for a minute.
        return ResponseEntity.ok()
                .header(HttpHeaders.CONNECTION, "close")
                .header(HttpHeaders.CONTENT_DISPOSITION, saveAs.toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.sizeBytes())
                .body(new InputStreamResource(file.content()));
    }
}
