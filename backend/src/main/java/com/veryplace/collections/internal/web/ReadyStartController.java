package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.CollectionNameTakenException;
import com.veryplace.collections.internal.service.ReadyStart;
import com.veryplace.collections.internal.service.ReadyStartService;
import com.veryplace.collections.internal.service.TooManyCollectionsException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Collections that are ready to start with, such as a guide. */
@RestController
@RequestMapping("/api/v1/ready-starts")
@RequiredArgsConstructor
class ReadyStartController {

    private final ReadyStartService starts;
    private final CollectionLimits limits;

    /** @param accountId not used, because the list is the same for everybody */
    @Operation(summary = "Show the ready collections", description = "With the names of everything in them.")
    @GetMapping
    ReadyStartsResponse showReadyStarts(@AuthenticationPrincipal UUID accountId) {
        return ReadyStartsResponse.create();
    }

    @Operation(
            summary = "Start with a ready collection",
            description =
                    "Makes a private collection with a few notes and tasks. After that, it is like every other one. The"
                            + " name gets a number when I have it already, such as \"Guide (2)\". At most 20 in one hour, together"
                            + " with saved copies.")
    @ApiErrors({TooManyCollectionsException.class, CollectionNameTakenException.class, TooManyRequestsException.class})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    StartedCollectionResponse useReadyStart(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody UseReadyStartRequest request) {
        limits.checkSave(accountId);

        return new StartedCollectionResponse(starts.use(accountId, request.start()));
    }

    record UseReadyStartRequest(@NotNull ReadyStart start) {}

    /** @param id the ID of the new collection */
    record StartedCollectionResponse(UUID id) {}
}
