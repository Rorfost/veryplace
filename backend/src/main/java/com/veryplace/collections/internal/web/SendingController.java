package com.veryplace.collections.internal.web;

import com.veryplace.collections.ProgramNotAcceptedException;
import com.veryplace.collections.internal.persistence.Sender;
import com.veryplace.collections.internal.service.AddingNeedsLoginException;
import com.veryplace.collections.internal.service.GuestFileTooLargeException;
import com.veryplace.collections.internal.service.InvalidWebsiteException;
import com.veryplace.collections.internal.service.SenderLimitException;
import com.veryplace.collections.internal.service.SenderNameNeededException;
import com.veryplace.collections.internal.service.SendingService;
import com.veryplace.collections.internal.service.WaitingListFullException;
import com.veryplace.collections.internal.service.WaitingThingNotFoundException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.FileTooLargeException;
import com.veryplace.common.Sha256;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.common.UserInput;
import com.veryplace.controls.SwitchedOffException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * For somebody who opened a link that only collects. Nobody needs a login here, unless the owner wants it.
 *
 * <p>The key of the visit and the key of the browser are in headers and not in the address, because many servers write every
 * address into a log.
 */
@RestController
@RequestMapping("/api/v1/collecting")
@RequiredArgsConstructor
class SendingController {

    /** Long enough that nobody can guess it. */
    private static final int SHORTEST_KEY = 32;

    private static final int LONGEST_KEY = 100;

    private static final String BROWSER_KEY = "X-Browser-Key";

    private final SendingService sending;

    @Operation(
            summary = "Show the collection to which I can add something",
            description =
                    "Needs no login, but the key that came from opening the link. The browser makes its own random key and"
                            + " keeps it. Only with this key or the same account, a person sees and takes back"
                            + " what they sent.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping
    CollectingPageResponse showCollectingPage(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @RequestHeader(name = BROWSER_KEY, required = false) @Size(min = SHORTEST_KEY, max = LONGEST_KEY)
                    String browserKey) {
        return CollectingPageResponse.from(
                sending.find(visitKey, senderOf(accountId, browserKey, null)), accountId != null);
    }

    @Operation(
            summary = "Add a note or a website to the collection that I opened",
            description =
                    "It waits until the owner keeps it, and only the owner sees it. Without an account, one browser can add"
                            + " 10 things in one day.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        AddingNeedsLoginException.class,
        SenderNameNeededException.class,
        InvalidWebsiteException.class,
        SenderLimitException.class,
        WaitingListFullException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/things")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void sendThing(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @RequestHeader(name = BROWSER_KEY, required = false) @Size(min = SHORTEST_KEY, max = LONGEST_KEY)
                    String browserKey,
            @Valid @RequestBody SendThingRequest body,
            HttpServletRequest request) {
        Sender sender = senderOf(accountId, browserKey, body.senderName());
        String network = ClientAddress.of(request);

        if (body.url() == null) {
            sending.sendNote(visitKey, sender, network, body.title(), body.text());
        } else {
            sending.sendWebsite(visitKey, sender, network, body.title(), body.url());
        }
    }

    @Operation(
            summary = "Add a file to the collection that I opened",
            description =
                    "The same rules as for a note. A file can have up to 10 MB without an account, and up to 20 MB with"
                            + " one. It uses the space of the owner. A web page (HTML) and a program do not work.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        AddingNeedsLoginException.class,
        SenderNameNeededException.class,
        GuestFileTooLargeException.class,
        FileTooLargeException.class,
        SwitchedOffException.class,
        ProgramNotAcceptedException.class,
        SenderLimitException.class,
        WaitingListFullException.class,
        TooManyRequestsException.class
    })
    @PostMapping(path = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void sendFile(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @RequestHeader(name = BROWSER_KEY, required = false) @Size(min = SHORTEST_KEY, max = LONGEST_KEY)
                    String browserKey,
            @RequestPart MultipartFile file,
            @RequestParam(required = false)
                    @Size(max = SendThingRequest.SENDER_LENGTH, message = SendThingRequest.SENDER_MESSAGE)
                    String senderName,
            HttpServletRequest request) {
        Sender sender = senderOf(accountId, browserKey, UserInput.onOneLine(senderName));

        sending.sendFile(visitKey, sender, ClientAddress.of(request), file);
    }

    @Operation(
            summary = "Take back something that I sent",
            description = "Works from the same browser or the same account, until the owner keeps it.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        WaitingThingNotFoundException.class,
        TooManyRequestsException.class
    })
    @DeleteMapping("/things/{sentThingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void takeBackThing(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(SharedCollectionController.VISIT_KEY) String visitKey,
            @RequestHeader(name = BROWSER_KEY, required = false) @Size(min = SHORTEST_KEY, max = LONGEST_KEY)
                    String browserKey,
            @PathVariable UUID sentThingId) {
        sending.takeBack(visitKey, senderOf(accountId, browserKey, null), sentThingId);
    }

    private static Sender senderOf(UUID accountId, String browserKey, String name) {
        return new Sender(
                accountId, browserKey == null ? null : Sha256.hash(browserKey), accountId == null ? name : null);
    }
}
