package com.veryplace.files.internal.web;

import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.controls.SwitchedOffException;
import com.veryplace.files.InvalidPictureException;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.files.internal.service.CollectionCovers;
import com.veryplace.files.internal.service.DownloadLimitException;
import com.veryplace.files.internal.service.FileNotFoundException;
import com.veryplace.files.internal.service.FilePreviews;
import com.veryplace.files.internal.service.FilesOffException;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Small pictures of files, and the covers of collections. All of them are JPEGs. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class PreviewController {

    /** The content behind one address never changes, so a browser can keep it. Only this browser, because it is private. */
    private static final CacheControl KEEP_IN_THIS_BROWSER =
            CacheControl.maxAge(Duration.ofDays(30)).cachePrivate().immutable();

    /** Not longer, because the owner can close the link. */
    private static final CacheControl KEEP_FOR_ONE_HOUR = CacheControl.maxAge(Duration.ofHours(1));

    private final FilePreviews previews;
    private final CollectionCovers covers;

    @Operation(
            summary = "Show a small picture of a file",
            description =
                    "Only for a JPEG and a PNG. Mine, or one that somebody shared with me. We make it once and never send the"
                            + " large file for it. Another kind of file, and a picture that we cannot read, has none.")
    @ApiErrors({
        FileNotFoundException.class,
        PictureNotFoundException.class,
        FilesOffException.class,
        DownloadLimitException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/files/{fileId}/preview", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showPreview(@AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        return answer(previews.open(accountId, fileId), KEEP_IN_THIS_BROWSER);
    }

    @Operation(
            summary = "Show a small picture of a file in a shared collection",
            description = "Needs no login. The key comes with the opened collection, and opens only pictures.")
    @ApiErrors({
        VisitEndedException.class,
        PictureNotFoundException.class,
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        FilesOffException.class,
        DownloadLimitException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/shared-pictures/{pictureKey}/files/{fileId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showSharedPreview(@PathVariable String pictureKey, @PathVariable UUID fileId) {
        return answer(previews.openForVisitor(pictureKey, fileId), KEEP_IN_THIS_BROWSER);
    }

    @Operation(
            summary = "Use an own picture as the cover of my collection",
            description =
                    "Send a form with one field \"file\": a JPEG or a PNG with at most 4 million pixels. We draw it again and"
                            + " do not keep the file. It uses my space, so it can also answer everything that an upload of a"
                            + " file answers. For one of our patterns, change the collection.")
    @ApiErrors({
        InvalidPictureException.class,
        CollectionNotFoundException.class,
        RightTooLowException.class,
        FileTooLargeException.class,
        SwitchedOffException.class,
        TooManyRequestsException.class
    })
    @PostMapping(path = "/collections/{collectionId}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeCover(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId, @RequestPart MultipartFile file)
            throws IOException {

        covers.change(accountId, collectionId, file.getInputStream());
    }

    @Operation(summary = "Show the picture on a collection", description = "Mine, or one that somebody shared with me.")
    @ApiErrors({CollectionNotFoundException.class, PictureNotFoundException.class})
    @GetMapping(path = "/collections/{collectionId}/cover", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showCover(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        return answer(covers.open(accountId, collectionId), KEEP_IN_THIS_BROWSER);
    }

    @Operation(
            summary = "Show the picture on a shared collection",
            description = "Needs no login. The key comes with the opened collection, and opens only pictures.")
    @ApiErrors({
        VisitEndedException.class,
        PictureNotFoundException.class,
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping(path = "/shared-pictures/{pictureKey}/cover", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showSharedCover(@PathVariable String pictureKey) {
        return answer(covers.openForVisitor(pictureKey), KEEP_IN_THIS_BROWSER);
    }

    @Operation(
            summary = "Show the picture on a collection in the preview of a chat",
            description =
                    "Needs no login. Works only while the collection has a link that opens at once: without a password, a limit"
                            + " or a day when it opens.")
    @ApiErrors({PictureNotFoundException.class, TooManyRequestsException.class})
    @GetMapping(path = "/shared-covers/{pictureId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showPublicCover(@PathVariable UUID pictureId, HttpServletRequest request) {
        return answer(covers.openPublic(pictureId, Visitor.of(request).address()), KEEP_FOR_ONE_HOUR);
    }

    private static ResponseEntity<byte[]> answer(byte[] picture, CacheControl howLong) {
        return ResponseEntity.ok().cacheControl(howLong).body(picture);
    }
}
