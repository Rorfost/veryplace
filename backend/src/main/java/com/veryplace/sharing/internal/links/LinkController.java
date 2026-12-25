package com.veryplace.sharing.internal.links;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.internal.access.InvalidEndDateException;
import com.veryplace.sharing.internal.access.InvalidOpenLimitException;
import com.veryplace.sharing.internal.access.ShareNameTakenException;
import com.veryplace.sharing.internal.access.UsernameNeededException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.Duration;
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
@RequestMapping("/api/v1/links")
@RequiredArgsConstructor
class LinkController {

    private static final RateLimit NEW_LINKS = new RateLimit("new-link", 100, Duration.ofHours(1));

    private final LinkService links;
    private final RateLimiter rateLimiter;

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
        LinkTargetOnVeryplaceException.class,
        InvalidEndDateException.class,
        InvalidOpenLimitException.class,
        ShareNameTakenException.class,
        UsernameNeededException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LinkResponse createLink(@AuthenticationPrincipal UUID accountId, @Valid @RequestBody CreateLinkRequest request) {
        rateLimiter.check(NEW_LINKS, accountId.toString());

        return links.create(accountId, request);
    }
}
