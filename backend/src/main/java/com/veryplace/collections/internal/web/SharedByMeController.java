package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.internal.service.OpenDoorService;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.SharingService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shared-by-me")
@RequiredArgsConstructor
class SharedByMeController {

    private final OpenDoorService doors;
    private final SharingService sharing;

    @Operation(
            summary = "Show everything of mine that other people can open",
            description =
                    "Collections, notes and files with an open link or with people, and the ones that I closed. For short links"
                            + " and texts, it has only how many there are.")
    @GetMapping
    SharedByMeResponse showSharedByMe(@AuthenticationPrincipal UUID accountId) {
        return SharedByMeResponse.from(doors.find(accountId));
    }

    @Operation(
            summary = "Close my thing for everybody else",
            description =
                    "Its link and its people stop at once, and nothing is lost. For a note or a file, people can still open it"
                            + " through a shared collection.")
    @ApiErrors({ThingNotFoundException.class, TooManyRequestsException.class})
    @PutMapping("/{kind}/{itemId}/closed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void closeForOthers(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        sharing.checkChangeLimit(accountId);
        doors.close(accountId, kind, itemId);
    }

    @Operation(
            summary = "Open my thing for others again",
            description = "The same people have access again, and the link works when it was on before.")
    @ApiErrors({ThingNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/{kind}/{itemId}/closed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void openForOthers(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        sharing.checkChangeLimit(accountId);
        doors.open(accountId, kind, itemId);
    }
}
