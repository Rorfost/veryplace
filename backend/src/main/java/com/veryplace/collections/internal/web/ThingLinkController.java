package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.internal.service.NoMainLinkException;
import com.veryplace.collections.internal.service.ThingLinkService;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.collections.internal.web.ThingLinksResponse.ThingLinkResponse;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.EditingNotPossibleException;
import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.InvalidOpenLimitException;
import com.veryplace.sharing.errors.InvalidOpeningDateException;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.errors.ShareNameTakenException;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.TooManyLinksException;
import com.veryplace.sharing.errors.UsernameNeededException;
import com.veryplace.sharing.qrcodes.QrCodeFormat;
import com.veryplace.sharing.qrcodes.QrCodes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.ZoneId;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Several links to the same thing. The first one comes from the share box of the thing. */
@RestController
@RequestMapping("/api/v1/thing-links/{kind}/{itemId}")
@RequiredArgsConstructor
class ThingLinkController {

    private final ThingLinkService links;
    private final SharingService sharing;

    @Operation(
            summary = "Show all links to my thing",
            description =
                    "Works for a collection, a note and a file. The link of the share box is first. A link that only"
                            + " collects has the role COLLECT.")
    @ApiErrors(ThingNotFoundException.class)
    @GetMapping
    ThingLinksResponse showThingLinks(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        return ThingLinksResponse.from(links.find(accountId, kind, itemId));
    }

    @Operation(
            summary = "Make one more link to my thing",
            description =
                    "Up to 10 for one thing. It has its own rules and its own numbers, so I can give one to each group of"
                            + " people. Only I see its label.")
    @ApiErrors({
        ThingNotFoundException.class,
        NoMainLinkException.class,
        TooManyLinksException.class,
        SharedItemLockedException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        NewAccountLimitException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ThingLinkResponse addThingLink(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @Valid @RequestBody NewThingLinkRequest request) {
        sharing.checkLimits(accountId);

        return ThingLinkResponse.from(
                links.add(accountId, kind, itemId, request.label(), request.name(), request.toRules()));
    }

    @Operation(
            summary = "Turn off all links to my thing",
            description = "Also the one that collects. People in the list keep their access.")
    @ApiErrors({ThingNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/turn-off")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void turnOffThingLinks(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        sharing.checkChangeLimit(accountId);
        links.turnOffAll(accountId, kind, itemId);
    }

    @Operation(
            summary = "Change one link to my thing",
            description = "Changes only the fields that the request has. null removes the label, the name or a rule.")
    @ApiErrors({
        ThingNotFoundException.class,
        SharedItemNotFoundException.class,
        SharedItemLockedException.class,
        EditingNotPossibleException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{linkId}")
    ThingLinkResponse changeThingLink(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID linkId,
            @Valid @RequestBody UpdateThingLinkRequest request) {
        sharing.checkChangeLimit(accountId);

        return ThingLinkResponse.from(links.change(accountId, kind, itemId, linkId, request.toRuleChanges()));
    }

    @Operation(
            summary = "Delete one link to my thing",
            description =
                    "Deletes the link and its numbers, and nobody can undo this. When it was the one in the share box,"
                            + " the oldest other one takes its place.")
    @ApiErrors({
        ThingNotFoundException.class,
        SharedItemNotFoundException.class,
        SharedItemLockedException.class,
        TooManyRequestsException.class
    })
    @DeleteMapping("/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteThingLink(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID linkId) {
        sharing.checkChangeLimit(accountId);
        links.delete(accountId, kind, itemId, linkId);
    }

    @Operation(
            summary = "Show how often people opened one link to my thing",
            description =
                    "Per day, with the kind of device and the websites where people came from. It never says who opened it.")
    @ApiErrors({ThingNotFoundException.class, SharedItemNotFoundException.class})
    @GetMapping("/{linkId}/analytics")
    AnalyticsResponse showThingLinkAnalytics(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID linkId,
            @Parameter(description = "How many days, together with today.")
                    @RequestParam(defaultValue = "30")
                    @Min(1)
                    @Max(365)
                    int days,
            @Parameter(
                            description = "Decides when a day starts, such as Asia/Kolkata.",
                            schema = @Schema(type = "string", defaultValue = "UTC"))
                    @RequestParam(defaultValue = "UTC")
                    ZoneId timeZone) {
        return links.findAnalytics(accountId, kind, itemId, linkId, days, timeZone);
    }

    @Operation(
            summary = "Get a QR code for one link to my thing",
            description = "As SVG for a page or PNG for printing. The code opens the link.")
    @ApiErrors({ThingNotFoundException.class, SharedItemNotFoundException.class})
    @GetMapping(
            path = "/{linkId}/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showThingLinkQrCode(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID linkId,
            @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(links.findCodeUrl(accountId, kind, itemId, linkId), format);
    }
}
