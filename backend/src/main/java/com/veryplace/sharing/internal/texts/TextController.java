package com.veryplace.sharing.internal.texts;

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
@RequestMapping("/api/v1/texts")
@RequiredArgsConstructor
class TextController {

    private final TextService texts;
    private final SharingService sharing;

    @Operation(
            summary = "Share a text",
            description =
                    "The text has up to 100,000 characters and stays exactly as it is. The title and all rules are"
                            + " optional, and the rules are the same as for a short link. Without a name, the link ends with a"
                            + " long code that nobody can guess. The answer never contains the password.")
    @ApiErrors({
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
    TextResponse shareText(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody CreateTextRequest request) {
        sharing.checkLimits(accountId);

        return texts.create(accountId, request);
    }

    @Operation(
            summary = "Show my shared texts",
            description = "The newest is first. The list has only the first 200 characters of each text.")
    @GetMapping
    TextsResponse showMyTexts(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return texts.findPage(accountId, cursor);
    }

    @Operation(
            summary = "Show one of my shared texts",
            description = "With the text, the link, the rules, and how often people opened it.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping("/{textId}")
    TextResponse showText(@AuthenticationPrincipal UUID accountId, @PathVariable UUID textId) {
        return texts.find(accountId, textId);
    }

    @Operation(
            summary = "Show how often people opened my shared text",
            description = "The same numbers as for a short link. We save nothing about the visitors.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping("/{textId}/analytics")
    AnalyticsResponse showTextAnalytics(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID textId,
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
        return texts.findAnalytics(accountId, textId, days, timeZone);
    }

    @Operation(
            summary = "Get a QR code for my shared text",
            description =
                    "A picture in the look of VeryPlace that opens the link with the code, so a printed one still works"
                            + " after a new name. SVG is best for printing, and PNG has 1024 x 1024 pixels.")
    @ApiErrors(SharedItemNotFoundException.class)
    @GetMapping(
            path = "/{textId}/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showTextQrCode(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID textId,
            @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(texts.findCodeUrl(accountId, textId), format);
    }

    @Operation(
            summary = "Change a shared text",
            description =
                    "Changes only the fields that the request has. null removes the title, the name, the end date,"
                            + " the password or the limit. Visitors see a new text at once. The rules work in the same way as for"
                            + " a short link. A text that VeryPlace blocked cannot be changed.")
    @ApiErrors({
        SharedItemNotFoundException.class,
        SharedItemLockedException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/{textId}")
    TextResponse changeText(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID textId,
            @Valid @RequestBody UpdateTextRequest request) {
        sharing.checkChangeLimit(accountId);

        return texts.update(accountId, textId, request);
    }

    @Operation(
            summary = "Delete a shared text",
            description = "Nobody can undo this. A text that VeryPlace blocked cannot be deleted.")
    @ApiErrors({SharedItemNotFoundException.class, SharedItemLockedException.class})
    @DeleteMapping("/{textId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteText(@AuthenticationPrincipal UUID accountId, @PathVariable UUID textId) {
        texts.delete(accountId, textId);
    }
}
