package com.veryplace.notes.internal.web;

import com.veryplace.access.RightTooLowException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.controls.SwitchedOffException;
import com.veryplace.files.InvalidPictureException;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.notes.internal.service.NoteNotFoundException;
import com.veryplace.notes.internal.service.NotePictures;
import com.veryplace.notes.internal.service.SharedNotePictures;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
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

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class NotePictureController {

    /** The content of a picture never changes, so a browser can keep it. Only this browser, because it is private. */
    private static final CacheControl KEEP_IN_THIS_BROWSER =
            CacheControl.maxAge(Duration.ofDays(30)).cachePrivate().immutable();

    private final NotePictures pictures;
    private final SharedNotePictures sharedPictures;

    @Operation(
            summary = "Add a picture to a note",
            description =
                    "Send a form with one field \"file\": a JPEG or a PNG with at most 4 million pixels. We draw it again as a"
                            + " JPEG and do not keep the file. After that, put the ID into the text of the note. A picture"
                            + " that no text has after one day is deleted. It uses the space of the owner of the note, so it can"
                            + " also answer everything that an upload of a file answers.")
    @ApiErrors({
        InvalidPictureException.class,
        NoteNotFoundException.class,
        RightTooLowException.class,
        FileTooLargeException.class,
        SwitchedOffException.class,
        TooManyRequestsException.class
    })
    @PostMapping(path = "/notes/{noteId}/pictures", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    NotePictureResponse addPicture(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId, @RequestPart MultipartFile file)
            throws IOException {

        return NotePictureResponse.from(pictures.add(accountId, noteId, file.getInputStream()));
    }

    @Operation(
            summary = "Show a picture of a note",
            description =
                    "A JPEG. Everybody who can read the note can see it. The owner also sees the ones in old versions.")
    @ApiErrors({NoteNotFoundException.class, PictureNotFoundException.class})
    @GetMapping(path = "/notes/{noteId}/pictures/{pictureId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showPicture(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId, @PathVariable UUID pictureId) {

        return answer(pictures.open(accountId, noteId, pictureId));
    }

    @Operation(
            summary = "Show a picture of a shared note",
            description =
                    "Needs no login. The key comes with the opened note, and opens only pictures. It works for 24 hours, and"
                            + " stops at once when the owner turns the link off.")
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
    @GetMapping(
            path = "/shared-pictures/{pictureKey}/notes/{noteId}/pictures/{pictureId}",
            produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> showSharedPicture(
            @PathVariable String pictureKey, @PathVariable UUID noteId, @PathVariable UUID pictureId) {

        return answer(sharedPictures.open(pictureKey, noteId, pictureId));
    }

    private static ResponseEntity<byte[]> answer(byte[] picture) {
        return ResponseEntity.ok().cacheControl(KEEP_IN_THIS_BROWSER).body(picture);
    }
}
