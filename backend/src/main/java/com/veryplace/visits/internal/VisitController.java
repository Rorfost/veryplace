package com.veryplace.visits.internal;

import com.veryplace.common.Browser;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
class VisitController {

    /** High enough for a college, where many people share one network. */
    private static final RateLimit VISITS_PER_HOUR = new RateLimit("visit", 300, Duration.ofHours(1));

    private final VisitTotalsRepository visits;
    private final RateLimiter rateLimiter;

    /** The visitor does nothing for this, so there is never an error because of too many visits. */
    @Operation(
            summary = "Count a visit",
            description =
                    "Needs no login and no CSRF token. The website sends it once when a tab opens VeryPlace, and not for"
                            + " the next pages. We save only how many visits a day had. Programs that open pages do not count.")
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void countVisit(@Valid @RequestBody CountVisitRequest request, HttpServletRequest http) {
        if (!Browser.isBot(http) && rateLimiter.tryOnce(VISITS_PER_HOUR, ClientAddress.of(http))) {
            visits.add(request);
        }
    }
}
