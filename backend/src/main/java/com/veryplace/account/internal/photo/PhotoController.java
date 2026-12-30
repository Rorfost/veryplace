package com.veryplace.account.internal.photo;

import com.veryplace.account.internal.google.GooglePhotoNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
class PhotoController {

    /** A new photo has a new address, so a browser can keep this one. Only this browser, because it is private. */
    private static final CacheControl KEEP_IN_THIS_BROWSER =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final PhotoService photos;

    @Operation(
            summary = "Save a new profile photo",
            description =
                    "Send a form with one field \"file\": a JPEG or a PNG with at most 2048 x 2048 pixels. We take the square"
                            + " in the middle, make it 512 x 512 pixels, and do not keep the file. It takes the place of"
                            + " the photo before.")
    @ApiErrors({
        InvalidPhotoException.class,
        FileTooLargeException.class,
        PhotosOffException.class,
        TooManyRequestsException.class
    })
    @PostMapping(path = "/accounts/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PhotoResponse saveMyPhoto(@AuthenticationPrincipal UUID accountId, @RequestPart MultipartFile file)
            throws IOException {

        return new PhotoResponse(photos.save(accountId, file.getInputStream()));
    }

    @Operation(
            summary = "Remove the profile photo",
            description = "Also works when there is none. The app then shows the first letter of the name.")
    @DeleteMapping("/accounts/me/photo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMyPhoto(@AuthenticationPrincipal UUID accountId) {
        photos.remove(accountId);
    }

    @Operation(
            summary = "Show the photo of my Google account",
            description =
                    "Only after a login with Google, and only so the user can look at it. We save nothing. To use it, send it"
                            + " back like every other photo.")
    @ApiErrors({GooglePhotoNotFoundException.class, PhotosOffException.class, TooManyRequestsException.class})
    @GetMapping(path = "/accounts/me/google-photo", produces = MediaType.IMAGE_JPEG_VALUE)
    byte[] showMyGooglePhoto(@AuthenticationPrincipal UUID accountId, @Parameter(hidden = true) HttpSession session) {

        return photos.loadFromGoogle(accountId, session);
    }

    @Operation(
            summary = "Show a profile photo",
            description = "A JPEG. The user can see it, and people who share something with this user.")
    @ApiErrors({PhotoNotFoundException.class, PhotosOffException.class, TooManyRequestsException.class})
    @GetMapping(path = "/profile-photos/{photoId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<ByteArrayResource> showPhoto(@AuthenticationPrincipal UUID accountId, @PathVariable UUID photoId)
            throws IOException {

        try (InputStream photo = photos.open(accountId, photoId)) {
            // First the whole photo, which is small. Otherwise a browser could get a half and keep it for one year.
            ByteArrayResource content = new ByteArrayResource(photo.readAllBytes());

            return ResponseEntity.ok().cacheControl(KEEP_IN_THIS_BROWSER).body(content);
        }
    }
}
