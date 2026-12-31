package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.CannotJoinException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.EditingNotPossibleException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For somebody who opened a link with "Can edit". It is here, because this module knows links and people. */
@RestController
@RequestMapping("/api/v1/joined-things")
@RequiredArgsConstructor
class JoinController {

    private final SharedVisits visits;
    private final AccessService access;

    @Operation(
            summary = "Edit the shared thing that I opened",
            description =
                    "Needs a login, and the key that came from opening the link. From then on, the thing is in \"Shared with"
                            + " me\", and the owner sees me in the list of people. Somebody who the owner removed cannot come"
                            + " back like this. Also works when I have access already.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        EditingNotPossibleException.class,
        CannotJoinException.class,
        TooManyRequestsException.class
    })
    @PostMapping
    JoinedThingResponse join(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey) {
        Visit visit = visits.check(visitKey);

        if (!visit.canEdit()) {
            throw new EditingNotPossibleException();
        }

        AccessKind kind = AccessKind.valueOf(visit.kind().name());
        access.joinWithLink(accountId, kind, visit.contentId(), visit.ownerId());

        return new JoinedThingResponse(kind, visit.contentId());
    }
}
