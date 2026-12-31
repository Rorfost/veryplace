package com.veryplace.files.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.files.internal.service.DownloadEndedException;
import com.veryplace.files.internal.service.DownloadLimitException;
import com.veryplace.files.internal.service.FilesOffException;
import com.veryplace.files.internal.service.OpenedFile;
import com.veryplace.files.internal.service.SharedFileService;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Gives a shared file to a visitor who opened its link a moment ago. Nobody needs a login here. */
@RestController
@RequestMapping("/api/v1/shared-files")
@RequiredArgsConstructor
class SharedFileController {

    private final SharedFileService sharedFiles;

    @Operation(
            summary = "Download a shared file",
            description =
                    "Needs no login. The key comes from opening the shared link, and works for 10 minutes. It stops at once"
                            + " when the owner turns the link off or deletes the file. A broken download can start again with the"
                            + " same key, up to 10 times.")
    @ApiErrors({
        DownloadEndedException.class,
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        FilesOffException.class,
        DownloadLimitException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/{downloadKey}", produces = MediaType.ALL_VALUE)
    ResponseEntity<InputStreamResource> downloadSharedFile(@PathVariable String downloadKey) {
        OpenedFile file = sharedFiles.open(downloadKey);

        return FileContent.answer(file);
    }
}
