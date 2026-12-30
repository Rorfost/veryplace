package com.veryplace.profiles.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.internal.service.PublicProfileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The pages of users for everybody. Nobody needs a login here. */
@RestController
@RequestMapping("/api/v1/profiles/{username}")
@RequiredArgsConstructor
class PublicProfileController {

    /** Short, because the user can turn the page off. Only this browser, so no server between us keeps it. */
    private static final CacheControl KEEP_FOR_A_MOMENT =
            CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate();

    private final PublicProfileService profiles;

    @Operation(
            summary = "Show the public profile of a user",
            description =
                    "Needs no login. An old username works too. The answer is the same when nobody has the username, and when"
                            + " the profile is off or stopped. After 100 of these in 10 minutes, the visitor must wait.")
    @ApiErrors({ProfileNotFoundException.class, TooManyRequestsException.class})
    @GetMapping
    PublicProfileResponse showProfile(@PathVariable String username, HttpServletRequest request) {
        return PublicProfileResponse.from(profiles.find(username, ClientAddress.of(request)));
    }

    @Operation(
            summary = "Show the photo on a public profile",
            description = "Needs no login. A JPEG. Only the photo that the profile shows now.")
    @ApiErrors({ProfileNotFoundException.class, TooManyRequestsException.class})
    @GetMapping(path = "/photos/{photoId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<ByteArrayResource> showProfilePhoto(
            @PathVariable String username, @PathVariable UUID photoId, HttpServletRequest request) throws IOException {

        try (InputStream photo = profiles.openPhoto(username, photoId, ClientAddress.of(request))) {
            ByteArrayResource content = new ByteArrayResource(photo.readAllBytes());

            return ResponseEntity.ok().cacheControl(KEEP_FOR_A_MOMENT).body(content);
        }
    }
}
