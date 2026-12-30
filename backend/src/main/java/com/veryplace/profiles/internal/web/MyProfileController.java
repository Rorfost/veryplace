package com.veryplace.profiles.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.internal.service.InvalidProfileLinkException;
import com.veryplace.profiles.internal.service.MyProfileService;
import com.veryplace.profiles.internal.service.ProfileThingClosedException;
import com.veryplace.profiles.internal.service.ProfileThingNotFoundException;
import com.veryplace.profiles.internal.service.ThingsOnProfile;
import com.veryplace.profiles.internal.service.TooManyProfileThingsException;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.qrcodes.QrCodeFormat;
import com.veryplace.sharing.qrcodes.QrCodes;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The public page of the user who is logged in. */
@RestController
@RequestMapping("/api/v1/my-profile")
@RequiredArgsConstructor
class MyProfileController {

    private final MyProfileService profiles;
    private final ThingsOnProfile things;

    @Operation(summary = "Show my public profile", description = "Also works before I turn it on.")
    @GetMapping
    MyProfileResponse showMyProfile(@AuthenticationPrincipal UUID accountId) {
        return MyProfileResponse.from(profiles.find(accountId));
    }

    @Operation(
            summary = "Change my public profile",
            description =
                    "Changes only the fields that the request has. isOn shows the page at /u/username to everybody, or hides"
                            + " everything on it at once. The links of the things on it still work after that.")
    @ApiErrors(TooManyRequestsException.class)
    @PatchMapping
    MyProfileResponse changeMyProfile(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody UpdateProfileRequest request) {
        profiles.checkChangeLimit(accountId);
        profiles.change(accountId, request.toChanges());

        return showMyProfile(accountId);
    }

    @Operation(
            summary = "Change the links on my public profile",
            description =
                    "Websites and email addresses, up to 10, in the order of the page. They take the place of all links before."
                            + " Visitors do not get a website that is dangerous.")
    @ApiErrors({InvalidProfileLinkException.class, TooManyRequestsException.class})
    @PutMapping("/links")
    MyProfileResponse changeMyProfileLinks(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody ProfileLinksRequest request) {
        profiles.checkChangeLimit(accountId);
        profiles.changeLinks(accountId, request.toLinks());

        return showMyProfile(accountId);
    }

    @Operation(
            summary = "Show one of my things on my public profile",
            description =
                    "A collection, a note, a file, a short link or a text, up to 24. Everybody must be able to open its link:"
                            + " it is on, and has no password, no end date and no limit. When this changes later, the page"
                            + " hides the thing. When the link is deleted, the thing leaves the page.")
    @ApiErrors({
        ProfileThingNotFoundException.class,
        ProfileThingClosedException.class,
        TooManyProfileThingsException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/things/{kind}/{thingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void showThing(
            @AuthenticationPrincipal UUID accountId, @PathVariable SharedItemKind kind, @PathVariable UUID thingId) {
        profiles.checkChangeLimit(accountId);
        things.add(accountId, kind, thingId);
    }

    @Operation(
            summary = "Take one of my things off my public profile",
            description = "The thing and its link stay as they are.")
    @ApiErrors(ProfileThingNotFoundException.class)
    @DeleteMapping("/things/{kind}/{thingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void hideThing(
            @AuthenticationPrincipal UUID accountId, @PathVariable SharedItemKind kind, @PathVariable UUID thingId) {
        things.takeAway(accountId, thingId);
    }

    @Operation(
            summary = "Sort the things on my public profile",
            description = "Things that are missing in the request come last, in their old order.")
    @ApiErrors(TooManyRequestsException.class)
    @PutMapping("/things")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void sortThings(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody SortThingsRequest request) {
        profiles.checkChangeLimit(accountId);
        things.sort(accountId, request.thingIds());
    }

    @Operation(
            summary = "Get a QR code for my public profile",
            description =
                    "A picture in the look of VeryPlace that opens the page. A printed one still works after a new username."
                            + " SVG is best for printing, and PNG has 1024 x 1024 pixels.")
    @ApiErrors(ProfileNotFoundException.class)
    @GetMapping(
            path = "/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showProfileQrCode(
            @AuthenticationPrincipal UUID accountId, @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(profiles.findUrl(accountId), format);
    }
}
