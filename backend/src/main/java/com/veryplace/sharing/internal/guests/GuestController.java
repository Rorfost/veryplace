package com.veryplace.sharing.internal.guests;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.internal.access.GuestLimitException;
import com.veryplace.sharing.internal.access.GuestNameTakenException;
import com.veryplace.sharing.internal.access.SharedItemLockedException;
import com.veryplace.sharing.internal.access.SharedItemNotFoundException;
import com.veryplace.sharing.internal.links.DangerousLinkTargetException;
import com.veryplace.sharing.internal.links.InvalidLinkTargetException;
import com.veryplace.sharing.internal.links.LinkTargetOnVeryplaceException;
import com.veryplace.sharing.internal.links.LinkTargetTooLongException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Everything about sharing without an account. Only {@link #keepGuestItems} needs a login. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class GuestController {

    private final GuestService guests;
    private final SharingService sharing;

    @Operation(
            summary = "Ask if people can share without an account",
            description = "Needs no login. We can turn this off at any time, for example when somebody sends spam.")
    @GetMapping("/guest-sharing")
    GuestSharingResponse showGuestSharing() {
        return new GuestSharingResponse(guests.isOn());
    }

    @Operation(
            summary = "Create a short link without an account",
            description =
                    "Needs no login. The link works for 30 days. With a name, it is /s/name, and the name must be free in"
                            + " all of VeryPlace. A password, an end date and a limit need an account. One network can"
                            + " share 20 things in one hour and 50 in one day.")
    @ApiErrors({
        GuestSharingOffException.class,
        GuestLimitException.class,
        InvalidLinkTargetException.class,
        LinkTargetTooLongException.class,
        DangerousLinkTargetException.class,
        LinkTargetOnVeryplaceException.class,
        GuestNameTakenException.class
    })
    @PostMapping("/guest-links")
    @ResponseStatus(HttpStatus.CREATED)
    GuestItemResponse createGuestLink(@Valid @RequestBody CreateGuestLinkRequest body, HttpServletRequest request) {
        return guests.createLink(body, ClientAddress.of(request));
    }

    @Operation(
            summary = "Share a text without an account",
            description = "Needs no login. The same rules as for a short link, with up to 10,000 characters.")
    @ApiErrors({GuestSharingOffException.class, GuestLimitException.class, GuestNameTakenException.class})
    @PostMapping("/guest-texts")
    @ResponseStatus(HttpStatus.CREATED)
    GuestItemResponse createGuestText(@Valid @RequestBody CreateGuestTextRequest body, HttpServletRequest request) {
        return guests.createText(body, ClientAddress.of(request));
    }

    @Operation(
            summary = "Delete something that a guest shared",
            description = "Needs no login, but the key from the answer when the item was made. Nobody can undo this.")
    @ApiErrors({SharedItemNotFoundException.class, SharedItemLockedException.class})
    @DeleteMapping("/guest-items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteGuestItem(@PathVariable UUID itemId, @RequestHeader("X-Item-Key") String key) {
        guests.delete(itemId, key);
    }

    @Operation(
            summary = "Keep what I shared before the login",
            description =
                    "Moves items of a guest into the account of this user. They have no end any more, and their links stay"
                            + " the same. Items that do not exist any more are left out.")
    @ApiErrors(TooManyRequestsException.class)
    @PostMapping("/accounts/me/guest-items")
    KeptGuestItemsResponse keepGuestItems(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody KeepGuestItemsRequest request) {

        sharing.checkChangeLimit(accountId);

        return guests.keep(accountId, request);
    }
}
