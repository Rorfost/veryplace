package com.veryplace.feedback.internal.reports;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content-reports")
@RequiredArgsConstructor
class ReportController {

    private final ReportService reports;

    @Operation(
            summary = "Report something that people share",
            description =
                    "Needs no login. For a public link or a public profile that is spam or harmful. We do not save"
                            + " who sent the report, only the email if there is one, and the owner never learns who"
                            + " it was. OTHER needs details. One network can send 20 reports in one hour and 50 in one day. Everything goes"
                            + " away after one year.")
    @ApiErrors({
        ReportDetailsNeededException.class,
        SharedItemNotFoundException.class,
        SharedItemBlockedException.class,
        ProfileNotFoundException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void sendReport(@Valid @RequestBody ReportRequest body, HttpServletRequest request) {
        reports.save(body, ClientAddress.of(request));
    }

    @Operation(
            summary = "Report a collection, a note or a file that somebody shares with me",
            description =
                    "For everybody who can open it, also when it has no public link. We do not save who sent the report,"
                            + " and the owner never learns who it was. The admin sees the owner, the kind and this report, and"
                            + " never the content, so it always needs details. The limits are the same as for a public"
                            + " link.")
    @ApiErrors({ReportDetailsNeededException.class, SharedItemNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/things")
    @ResponseStatus(HttpStatus.CREATED)
    void reportThing(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody ThingReportRequest body) {
        reports.saveAboutThing(accountId, body);
    }
}
