package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.InvalidOpenLimitException;
import com.veryplace.sharing.errors.InvalidOpeningDateException;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.errors.ShareNameTakenException;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.errors.UsernameNeededException;
import com.veryplace.sharing.qrcodes.QrCodeFormat;
import com.veryplace.sharing.qrcodes.QrCodes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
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

@RestController
@RequestMapping("/api/v1/links")
@RequiredArgsConstructor
class LinkController {

    private final LinkService links;
    private final SharingService sharing;

    @Operation(
            summary = "Create a short link",
            description =
                    "Accepts only public websites, and adds https:// when it is missing. The same address twice gives two"
                            + " links. With a name, the link is /s/username/name. The name must be new only among the"
                            + " links of this user. The link stops working at expiresAt, between 1 minute and 10 years"
                            + " from now, or after maxOpens opens, between 1 and 1,000,000. Without them, it has no"
                            + " end and no limit. The answer never contains the password.")
    @ApiErrors({
        InvalidLinkTargetException.class,
        LinkTargetTooLongException.class,
        DangerousLinkTargetException.class,
        LinkTargetOnVeryplaceException.class,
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
    LinkResponse createLink(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody CreateLinkRequest request) {
        sharing.checkLimits(accountId);

        return links.create(accountId, request);
    }

    @Operation(summary = "Show my short links", description = "The newest is first.")
    @ApiErrors({InvalidLinkTargetException.class, LinkTargetTooLongException.class, LinkTargetOnVeryplaceException.class
    })
    @GetMapping
    LinksResponse showMyLinks(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "A part of the long address, the name or the code. A whole short link works too.")
                    @RequestParam(required = false)
                    @Size(max = 2048)
                    String search,
            @Parameter(
                            description =
                                    "Only the links that open exactly this address. A website that cannot have a short link"
                                            + " gives the same error as for a new link.")
                    @RequestParam(required = false)
                    String targetUrl,
            @Parameter(
                            description =
                                    "true shows only the links that people can open now, and false only the others, such"
                                            + " as a link that is turned off.")
                    @RequestParam(required = false)
                    Boolean working,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return links.findPage(accountId, search, targetUrl, working, cursor);
    }

    @Operation(
            summary = "Show one of my short links",
            description = "With the short address, the rules, and how often people opened it.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping("/{linkId}")
    LinkResponse showLink(@AuthenticationPrincipal UUID accountId, @PathVariable UUID linkId) {
        return links.find(accountId, linkId);
    }

    @Operation(
            summary = "Show how often people opened my short link",
            description =
                    "The numbers of the last days, for each day, website and kind of device. We save only numbers and"
                            + " nothing about the visitors, so the answer cannot say how many different people came. Bots"
                            + " count only when the link has a limit. We keep the numbers for one year.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping("/{linkId}/analytics")
    AnalyticsResponse showLinkAnalytics(
            @AuthenticationPrincipal UUID accountId,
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
        return links.findAnalytics(accountId, linkId, days, timeZone);
    }

    @Operation(
            summary = "Get a QR code for my short link",
            description =
                    "A picture in the look of VeryPlace that opens the link with the code, so a printed one still works"
                            + " after a new name. SVG is best for printing, and PNG has 1024 x 1024 pixels.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping(
            path = "/{linkId}/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showLinkQrCode(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID linkId,
            @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(links.findCodeUrl(accountId, linkId), format);
    }

    @Operation(
            summary = "Change a short link",
            description =
                    "Changes only the fields that the request has. null removes the name, the end date, the password or"
                            + " the limit. An old name stops at once, but the link with the code always works. Opens from"
                            + " before still count for a new limit. With turnedOff, the link stops or starts again. A"
                            + " link that VeryPlace blocked cannot be changed.")
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemLockedException.class,
        InvalidLinkTargetException.class,
        LinkTargetTooLongException.class,
        DangerousLinkTargetException.class,
        LinkTargetOnVeryplaceException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{linkId}")
    LinkResponse changeLink(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID linkId,
            @Valid @RequestBody UpdateLinkRequest request) {
        sharing.checkChangeLimit(accountId);

        return links.update(accountId, linkId, request);
    }

    @Operation(
            summary = "Delete a short link",
            description = "Nobody can undo this. A link that VeryPlace blocked cannot be deleted.")
    @ApiErrors({SharedItemNotFoundException.class, SharedItemLockedException.class})
    @DeleteMapping("/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteLink(@AuthenticationPrincipal UUID accountId, @PathVariable UUID linkId) {
        links.delete(accountId, linkId);
    }
}
