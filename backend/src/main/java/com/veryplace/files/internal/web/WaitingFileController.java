package com.veryplace.files.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.files.internal.service.DownloadLimitException;
import com.veryplace.files.internal.service.FileNotFoundException;
import com.veryplace.files.internal.service.FilesOffException;
import com.veryplace.files.internal.service.WaitingFileService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Files that somebody sent for one of my collections. */
@RestController
@RequestMapping("/api/v1/waiting-files")
@RequiredArgsConstructor
class WaitingFileController {

    private final WaitingFileService waitingFiles;

    @Operation(
            summary = "Download a file that waits for me",
            description = "Somebody sent it for one of my collections. So I can look at it before I keep it.")
    @ApiErrors({FileNotFoundException.class, FilesOffException.class, DownloadLimitException.class})
    @GetMapping(path = "/{fileId}/content", produces = MediaType.ALL_VALUE)
    ResponseEntity<InputStreamResource> downloadWaitingFile(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        return FileContent.answer(waitingFiles.open(accountId, fileId));
    }
}
