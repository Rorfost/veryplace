package com.veryplace.files.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.files.internal.service.FileAlreadySharedException;
import com.veryplace.files.internal.service.FileBlockedException;
import com.veryplace.files.internal.service.FileNotFoundException;
import com.veryplace.files.internal.service.FileNotSharedException;
import com.veryplace.files.internal.service.FileShareService;
import com.veryplace.files.internal.service.ProgramNotShareableException;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.ShareRequest;
import com.veryplace.sharing.ShareResponse;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.UpdateShareRequest;
import com.veryplace.sharing.errors.EditingNotPossibleException;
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

/** The link to a file, for its owner. One file has at most one link. */
@RestController
@RequestMapping("/api/v1/files/{fileId}")
@RequiredArgsConstructor
class FileShareController {

    private final FileShareService shares;
    private final SharingService sharing;

    @Operation(
            summary = "Share a file",
            description =
                    "Makes a link that everyone can use without a login. All rules are optional, and they are the same as"
                            + " for a short link. Without a name, the link ends with a long code that nobody can guess. The"
                            + " answer never contains the password. A program, such as a file that ends with .exe, cannot"
                            + " have a link.")
    @ApiErrors({
        FileNotFoundException.class,
        FileAlreadySharedException.class,
        ProgramNotShareableException.class,
        FileBlockedException.class,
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
    ShareResponse shareFile(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID fileId,
            @Valid @RequestBody ShareRequest request) {
        sharing.checkLimits(accountId);

        return ShareResponse.from(shares.share(accountId, fileId, request.name(), request.toRules()));
    }

    @Operation(
            summary = "Change the link to a file",
            description =
                    "Changes only the fields that the request has. null removes the name, the end date, the password or the"
                            + " limit. A link that VeryPlace blocked cannot be changed.")
    @ApiErrors({
        FileNotFoundException.class,
        FileNotSharedException.class,
        SharedItemLockedException.class,
        EditingNotPossibleException.class,
        InvalidEndDateException.class,
        InvalidOpeningDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/share")
    ShareResponse changeFileShare(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID fileId,
            @Valid @RequestBody UpdateShareRequest request) {
        sharing.checkChangeLimit(accountId);

        return ShareResponse.from(shares.change(accountId, fileId, request.toRuleChanges()));
    }

    @Operation(
            summary = "Stop sharing a file",
            description =
                    "Deletes the link and its numbers, and nobody can undo this. The file stays and is private again. A link"
                            + " that VeryPlace blocked cannot be deleted.")
    @ApiErrors({FileNotFoundException.class, FileNotSharedException.class, SharedItemLockedException.class})
    @DeleteMapping("/share")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopSharingFile(@AuthenticationPrincipal UUID accountId, @PathVariable UUID fileId) {
        shares.stop(accountId, fileId);
    }

    @Operation(
            summary = "Show how often people downloaded my shared file",
            description = "The same numbers as for a short link. We save nothing about the visitors.")
    @ApiErrors({FileNotFoundException.class, FileNotSharedException.class})
    @GetMapping("/analytics")
    AnalyticsResponse showFileAnalytics(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID fileId,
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
        return shares.findAnalytics(accountId, fileId, days, timeZone);
    }

    @Operation(
            summary = "Get a QR code for my shared file",
            description =
                    "A picture in the look of VeryPlace that opens the link with the code, so a printed one still works"
                            + " after a new name. SVG is best for printing, and PNG has 1024 x 1024 pixels.")
    @ApiErrors({FileNotFoundException.class, FileNotSharedException.class})
    @GetMapping(
            path = "/qr-code",
            produces = {"image/svg+xml", MediaType.IMAGE_PNG_VALUE})
    ResponseEntity<Resource> showFileQrCode(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID fileId,
            @RequestParam(defaultValue = "SVG") QrCodeFormat format) {
        return QrCodes.answer(shares.findCodeUrl(accountId, fileId), format);
    }
}
