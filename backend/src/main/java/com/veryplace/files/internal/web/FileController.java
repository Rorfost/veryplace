package com.veryplace.files.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.files.internal.service.DailyUploadLimitException;
import com.veryplace.files.internal.service.EmptyFileException;
import com.veryplace.files.internal.service.FilesOffException;
import com.veryplace.files.internal.service.UploadService;
import com.veryplace.files.internal.service.WebPageNotAllowedException;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
class FileController {

    private final UploadService uploads;

    @Operation(
            summary = "Upload a file",
            description =
                    "Send a form with one field \"file\". A file can have up to 20 MB, and one user can upload 500 MB in"
                            + " one day. Every type works, only a web page (HTML) must be in a ZIP file. The file is private:"
                            + " only its owner can open it.")
    @ApiErrors({
        EmptyFileException.class,
        WebPageNotAllowedException.class,
        FileTooLargeException.class,
        FilesOffException.class,
        DailyUploadLimitException.class,
        TooManyRequestsException.class
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    FileResponse uploadFile(@AuthenticationPrincipal UUID accountId, @RequestPart MultipartFile file) {
        return FileResponse.from(uploads.upload(accountId, file));
    }
}
