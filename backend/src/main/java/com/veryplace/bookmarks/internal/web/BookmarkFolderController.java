package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkFolderNameTakenException;
import com.veryplace.bookmarks.internal.service.BookmarkFolderNotFoundException;
import com.veryplace.bookmarks.internal.service.BookmarkFolderService;
import com.veryplace.bookmarks.internal.service.BookmarkLimits;
import com.veryplace.bookmarks.internal.service.TooManyBookmarkFoldersException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookmark-folders")
@RequiredArgsConstructor
class BookmarkFolderController {

    private final BookmarkFolderService folders;
    private final BookmarkLimits limits;

    @Operation(summary = "Show my folders for bookmarks", description = "All of them, from A to Z.")
    @GetMapping
    BookmarkFoldersResponse showMyFolders(@AuthenticationPrincipal UUID accountId) {
        return BookmarkFoldersResponse.from(folders.findAll(accountId));
    }

    @Operation(
            summary = "Create a folder for bookmarks",
            description =
                    "Each name exists only once. A folder is never inside another one. A user can have up to 200.")
    @ApiErrors({
        BookmarkFolderNameTakenException.class,
        TooManyBookmarkFoldersException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookmarkFolderResponse createFolder(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody BookmarkFolderRequest request) {
        limits.checkChange(accountId);

        return BookmarkFolderResponse.from(folders.create(accountId, request.name()));
    }

    @Operation(summary = "Rename a folder for bookmarks")
    @ApiErrors({
        BookmarkFolderNotFoundException.class,
        BookmarkFolderNameTakenException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{folderId}")
    BookmarkFolderResponse renameFolder(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID folderId,
            @Valid @RequestBody BookmarkFolderRequest request) {
        limits.checkChange(accountId);

        return BookmarkFolderResponse.from(folders.rename(accountId, folderId, request.name()));
    }

    @Operation(
            summary = "Delete a folder for bookmarks",
            description = "The bookmarks in it are not deleted. They are in no folder after that.")
    @ApiErrors(BookmarkFolderNotFoundException.class)
    @DeleteMapping("/{folderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFolder(@AuthenticationPrincipal UUID accountId, @PathVariable UUID folderId) {
        folders.delete(accountId, folderId);
    }
}
