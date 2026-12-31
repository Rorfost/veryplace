package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.SharedCollectionService;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.OpenedNoteResponse;
import com.veryplace.sharing.Visitor;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A shared collection for somebody who opened its link. Nobody needs a login here.
 *
 * <p>The key of the visit is in a header and not in the address, because many servers write every address into a log.
 */
@RestController
@RequestMapping("/api/v1/shared-collection")
@RequiredArgsConstructor
class SharedCollectionController {

    static final String VISIT_KEY = "X-Visit-Key";

    private final SharedCollectionService shared;

    @Operation(
            summary = "Show the shared collection that I opened",
            description =
                    "Needs no login, but the key that came from opening the link. It shows what is in the collection now. It"
                            + " counts nothing, so a visitor can load it again. It stops at once when the owner closes the"
                            + " link, and after 24 hours.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping
    SharedCollectionResponse showSharedCollection(
            @AuthenticationPrincipal UUID accountId, @RequestHeader(VISIT_KEY) String visitKey) {
        return SharedCollectionResponse.from(shared.find(visitKey, accountId));
    }

    @Operation(
            summary = "Read a note in the shared collection that I opened",
            description = "Needs the key that I got when I opened the link.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        ThingNotFoundException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/notes/{noteId}")
    OpenedNoteResponse showSharedNote(@PathVariable UUID noteId, @RequestHeader(VISIT_KEY) String visitKey) {
        return shared.findNote(visitKey, noteId);
    }

    @Operation(
            summary = "Start the download of a file in the shared collection that I opened",
            description =
                    "Gives the address of the content for the next 10 minutes. The download counts for the traffic of the"
                            + " owner. It can also answer FILES_OFF and DOWNLOAD_LIMIT_REACHED, like its download.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        ThingNotFoundException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/files/{fileId}/downloads")
    SharedDownloadResponse startSharedDownload(
            @PathVariable UUID fileId, @RequestHeader(VISIT_KEY) String visitKey, HttpServletRequest request) {
        return new SharedDownloadResponse(
                shared.allowDownload(visitKey, fileId, Visitor.of(request).address()));
    }
}
