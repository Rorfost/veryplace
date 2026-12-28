package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The space for the files of one user. */
@RestController
@RequestMapping("/api/v1/file-storage")
@RequiredArgsConstructor
class FileStorageController {

    private final FileService files;

    @Operation(
            summary = "Show how much space my files use",
            description = "Also says if files are on. Files in the trash still use space.")
    @GetMapping
    FileStorageResponse showMyFileStorage(@AuthenticationPrincipal UUID accountId) {
        return FileStorageResponse.from(files.findUsage(accountId));
    }
}
