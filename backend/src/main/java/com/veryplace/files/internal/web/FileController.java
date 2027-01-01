package com.veryplace.files.internal.web;

import com.veryplace.access.AccessService;
import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionFullException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.controls.SwitchedOffException;
import com.veryplace.files.internal.service.DailyUploadLimitException;
import com.veryplace.files.internal.service.DownloadLimitException;
import com.veryplace.files.internal.service.EmptyFileException;
import com.veryplace.files.internal.service.FileDetails;
import com.veryplace.files.internal.service.FileNotFoundException;
import com.veryplace.files.internal.service.FileService;
import com.veryplace.files.internal.service.FilesOffException;
import com.veryplace.files.internal.service.HarmfulFileException;
import com.veryplace.files.internal.service.OpenedFile;
import com.veryplace.files.internal.service.OwnerStorageFullException;
import com.veryplace.files.internal.service.ProgramNotShareableException;
import com.veryplace.files.internal.service.StorageFullException;
import com.veryplace.files.internal.service.UploadService;
import com.veryplace.files.internal.service.UserStorageFullException;
import com.veryplace.files.internal.service.WebPageNotAllowedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
class FileController {

    private static final String IN_A_COLLECTION =
            " With a collection, the file goes into it at once, belongs to its owner and uses the space of the owner. One"
                    + " person can use up to a quarter of the space of somebody else.";

    private final UploadService uploads;
    private final FileService files;
    private final AccessService access;

    @Operation(
            summary = "Upload a file",
            description =
                    "Send a form with one field \"file\". A file can have up to 20 MB, and one user can upload 200 MB in"
                            + " one day. Every type works, only a web page (HTML) must be in a ZIP file. The file is private:"
                            + " only its owner can open it." + IN_A_COLLECTION)
    @ApiErrors({
        CollectionNotFoundException.class,
        CollectionFullException.class,
        RightTooLowException.class,
        OwnerStorageFullException.class,
        EmptyFileException.class,
        WebPageNotAllowedException.class,
        HarmfulFileException.class,
        FileTooLargeException.class,
        FilesOffException.class,
        DailyUploadLimitException.class,
        StorageFullException.class,
        SwitchedOffException.class,
        UserStorageFullException.class,
        TooManyRequestsException.class
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    FileResponse uploadFile(
            @AuthenticationPrincipal UUID accountId,
            @RequestPart MultipartFile file,
            @RequestParam(required = false) UUID collectionId) {

        FileDetails details = uploads.upload(accountId, file, collectionId);

        return FileResponse.from(details, access.describe(accountId, details.file()));
    }

    @Operation(summary = "Show my files", description = "The newest is first. Files in the trash are not in the list.")
    @GetMapping
    FilesResponse showMyFiles(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return FilesResponse.from(files.findPage(accountId, cursor));
    }

    @Operation(
            summary = "Show a file",
            description =
                    "Mine, or one that somebody shared with me. Only the facts, such as the name. Not the content.")
    @ApiErrors(FileNotFoundException.class)
    @GetMapping("/{fileId}")
    FileResponse showFile(@AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        FileDetails details = files.find(accountId, fileId);

        return FileResponse.from(details, access.describe(accountId, details.file()));
    }

    @Operation(
            summary = "Download a file",
            description =
                    "Mine, or one that somebody shared with me. Gives the file back exactly as it was. The browser saves it"
                            + " under its name and never shows it.")
    @ApiErrors({
        FileNotFoundException.class,
        FilesOffException.class,
        DownloadLimitException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/{fileId}/content", produces = MediaType.ALL_VALUE)
    ResponseEntity<InputStreamResource> downloadFile(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        OpenedFile file = files.open(accountId, fileId);

        return FileContent.answer(file);
    }

    @Operation(
            summary = "Rename a file",
            description =
                    "Send the whole name with its ending, such as \"photo.jpg\". A file with a link cannot get the name of a"
                            + " program.")
    @ApiErrors({FileNotFoundException.class, ProgramNotShareableException.class})
    @PatchMapping("/{fileId}")
    FileResponse renameFile(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID fileId,
            @Valid @RequestBody RenameFileRequest request) {
        return FileResponse.from(files.rename(accountId, fileId, request.name()));
    }

    @Operation(
            summary = "Delete a file",
            description =
                    "The file goes to the trash. From now on, nobody can see or download it. The owner can restore"
                            + " it for 30 days.")
    @ApiErrors(FileNotFoundException.class)
    @DeleteMapping("/{fileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFile(@AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        files.moveToTrash(accountId, fileId);
    }

    @Operation(
            summary = "Restore a deleted file",
            description =
                    "Works for 30 days after the file was deleted. Its link works again too. A file that is not in"
                            + " the trash stays the same.")
    @ApiErrors(FileNotFoundException.class)
    @PostMapping("/{fileId}/restore")
    FileResponse restoreFile(@AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        return FileResponse.from(files.restore(accountId, fileId));
    }
}
