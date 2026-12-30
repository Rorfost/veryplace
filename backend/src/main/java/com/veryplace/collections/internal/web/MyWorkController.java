package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionLimits;
import com.veryplace.collections.internal.service.InvalidWorkReminderException;
import com.veryplace.collections.internal.service.WorkNotFoundException;
import com.veryplace.collections.internal.service.WorkService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** What I took and what others gave me, in all collections. */
@RestController
@RequestMapping("/api/v1/my-work")
@RequiredArgsConstructor
class MyWorkController {

    private final WorkService work;
    private final CollectionLimits limits;

    @Operation(
            summary = "Show what I have to do in collections",
            description = "Without things that are gone, and without collections that I cannot open anymore.")
    @GetMapping
    MyWorkResponse showMyWork(@AuthenticationPrincipal UUID accountId) {
        return MyWorkResponse.from(work.findMine(accountId));
    }

    @Operation(
            summary = "Tick something that I have",
            description = "When the owner checks the work first, it waits for the owner.")
    @ApiErrors({WorkNotFoundException.class, TooManyRequestsException.class})
    @PutMapping("/{workId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeMyWork(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID workId,
            @Valid @RequestBody MyWorkRequest request) {
        limits.checkChange(accountId);
        work.changeMine(accountId, workId, request.isDone());
    }

    @Operation(summary = "Remind me", description = "One email at this time. Nobody else sees it.")
    @ApiErrors({WorkNotFoundException.class, InvalidWorkReminderException.class, TooManyRequestsException.class})
    @PutMapping("/{workId}/reminder")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remindMe(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID workId,
            @Valid @RequestBody WorkReminderRequest request) {
        limits.checkChange(accountId);
        work.remindMe(accountId, workId, request.remindAt());
    }

    @Operation(summary = "Give something back", description = "\"I can't.\" Then the thing is free again.")
    @ApiErrors(WorkNotFoundException.class)
    @DeleteMapping("/{workId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void giveBack(@AuthenticationPrincipal UUID accountId, @PathVariable UUID workId) {
        work.giveBack(accountId, workId);
    }
}
