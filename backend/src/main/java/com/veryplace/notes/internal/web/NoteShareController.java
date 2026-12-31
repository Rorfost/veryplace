package com.veryplace.notes.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.notes.internal.service.NoteAlreadySharedException;
import com.veryplace.notes.internal.service.NoteNotFoundException;
import com.veryplace.notes.internal.service.NoteNotSharedException;
import com.veryplace.notes.internal.service.NoteShareService;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.ShareRequest;
import com.veryplace.sharing.ShareResponse;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.UpdateShareRequest;
import com.veryplace.sharing.errors.InvalidEndDateException;
import com.veryplace.sharing.errors.InvalidOpenLimitException;
import com.veryplace.sharing.errors.InvalidOpeningDateException;
import com.veryplace.sharing.errors.NewAccountLimitException;
import com.veryplace.sharing.errors.ShareNameTakenException;
import com.veryplace.sharing.errors.SharedItemLockedException;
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

/** The link to a note, for its owner. One note has at most one link. */
@RestController
@RequestMapping("/api/v1/notes/{noteId}")
@RequiredArgsConstructor
class NoteShareController {

    private final NoteShareService shares;
    private final SharingService sharing;

    @Operation(
            summary = "Share a note",
            description =
                    "Makes a link that everyone can use without a login. Visitors see the title and the text as they are now,"
                            + " also after a change, and never the folder, the tags or the pin. All rules are optional, and"
                            + " they are the same as for a short link. Without a name, the link ends with a long code that"
                            + " nobody can guess. The answer never contains the password.")
    @ApiErrors({
        NoteNotFoundException.class,
        NoteAlreadySharedException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        NewAccountLimitException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/share")
    @ResponseStatus(HttpStatus.CREATED)
    ShareResponse shareNote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
            @Valid @RequestBody ShareRequest request) {
        sharing.checkLimits(accountId);

        return ShareResponse.from(shares.share(accountId, noteId, request.name(), request.toRules()));
    }

    @Operation(
            summary = "Change the link to a note",
            description =
                    "Changes only the fields that the request has. null removes the name, the end date, the password or the"
                            + " limit. turnedOff closes the link, and the same link works again later. A"
                            + " link that VeryPlace blocked cannot be changed.")
    @ApiErrors({
        NoteNotFoundException.class,
        NoteNotSharedException.class,
        SharedItemLockedException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/share")
    ShareResponse changeNoteShare(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
            @Valid @RequestBody UpdateShareRequest request) {
        sharing.checkChangeLimit(accountId);

        return ShareResponse.from(shares.change(accountId, noteId, request.toRuleChanges()));
    }

    @Operation(
            summary = "Delete the link to a note",
            description =
                    "Deletes the link and its numbers, and nobody can undo this. The note stays and is private again. A link"
                            + " that VeryPlace blocked cannot be deleted.")
    @ApiErrors({NoteNotFoundException.class, NoteNotSharedException.class, SharedItemLockedException.class})
    @DeleteMapping("/share")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopSharingNote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID noteId) {
        shares.stop(accountId, noteId);
    }

    @Operation(
            summary = "Show how often people opened my shared note",
            description = "The same numbers as for a short link. We save nothing about the visitors.")
    @ApiErrors({NoteNotFoundException.class, NoteNotSharedException.class})
    @GetMapping("/analytics")
    AnalyticsResponse showNoteAnalytics(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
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
        return shares.findAnalytics(accountId, noteId, days, timeZone);
    }

    @Operation(
            summary = "Get a QR code for my shared note",
            description =
                    "A picture in the look of VeryPlace that opens the link with the code, so a printed one still works"
                            + " after a new name. SVG is best for printing, and PNG has 1024 x 1024 pixels.")
    @ApiErrors({NoteNotFoundException.class, NoteNotSharedException.class})
    @GetMapping(
            path = "/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showNoteQrCode(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID noteId,
            @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(shares.findCodeUrl(accountId, noteId), format);
    }
}
