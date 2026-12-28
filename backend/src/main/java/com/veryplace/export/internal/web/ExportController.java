package com.veryplace.export.internal.web;

import com.veryplace.account.ConfirmOwnerRequest;
import com.veryplace.account.errors.NoPasswordException;
import com.veryplace.account.errors.WrongCurrentPasswordException;
import com.veryplace.account.errors.WrongUsernameException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.export.internal.service.ExportNotConfirmedException;
import com.veryplace.export.internal.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts/me/export")
@RequiredArgsConstructor
class ExportController {

    private static final String ZIP = "application/zip";

    private final ExportService exports;

    @Operation(
            summary = "Confirm the download of all my data",
            description =
                    "Needs the current password, or the username when the account has no password. After it, this device"
                            + " can download the data for 10 minutes. Possible 5 times in one day.")
    @ApiErrors({
        WrongCurrentPasswordException.class,
        WrongUsernameException.class,
        NoPasswordException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    ConfirmedExportResponse confirmExport(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody ConfirmOwnerRequest request,
            @Parameter(hidden = true) HttpSession login) {

        return new ConfirmedExportResponse(exports.confirm(accountId, request, login));
    }

    @Operation(
            summary = "Download all my data",
            description = "A ZIP file with notes, tasks, bookmarks, files, links and everything else of the account. We"
                    + " make it during the download and never save it, so its size is not known before.")
    @ApiErrors({ExportNotConfirmedException.class, TooManyRequestsException.class})
    @GetMapping(produces = ZIP)
    void downloadExport(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(hidden = true) HttpSession login,
            HttpServletResponse response)
            throws IOException {

        exports.checkIsPossible(accountId, login);

        ContentDisposition saveAs = ContentDisposition.attachment()
                .filename("veryplace-%s.zip".formatted(LocalDate.now(ZoneOffset.UTC)))
                .build();

        response.setContentType(ZIP);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, saveAs.toString());

        try {
            exports.write(accountId, response.getOutputStream());
        } catch (UncheckedIOException exception) {
            // Mostly a user who stopped the download. The server knows this error and closes the connection.
            throw exception.getCause();
        }
    }
}
