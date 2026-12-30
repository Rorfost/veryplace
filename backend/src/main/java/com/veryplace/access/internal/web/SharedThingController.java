package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.ClosedThings;
import com.veryplace.access.CopyRules;
import com.veryplace.access.RightTooLowException;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.access.internal.service.AccessLimits;
import com.veryplace.access.internal.service.InvitationLimits;
import com.veryplace.access.internal.service.OthersWithAccess;
import com.veryplace.access.internal.service.OwnAccessException;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.access.internal.service.PersonNotInListException;
import com.veryplace.access.internal.service.RightNotPossibleException;
import com.veryplace.access.internal.service.SharedThingNotFoundException;
import com.veryplace.access.internal.service.TooManyPeopleException;
import com.veryplace.access.internal.service.UsernameNotFoundException;
import com.veryplace.access.internal.web.ThingAccessResponse.ThroughCollection;
import com.veryplace.account.AccountService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The people who can open one of my things. A thing is a collection, a note or a file. */
@RestController
@RequestMapping("/api/v1/access/{kind}/{itemId}")
@RequiredArgsConstructor
class SharedThingController {

    private final PeopleService people;
    private final AccountService accounts;
    private final AccessLimits limits;
    private final InvitationLimits invitations;
    private final ClosedThings closedThings;
    private final CopyRules copyRules;
    private final ThingDirectory things;

    @Operation(summary = "Show who has access to my thing", description = "Only its owner can see this.")
    @ApiErrors(SharedThingNotFoundException.class)
    @GetMapping
    ThingAccessResponse showPeople(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        List<AccessPerson> found = people.findPeople(accountId, kind, itemId);
        List<UUID> accountIds = found.stream()
                .map(AccessPerson::accountId)
                .filter(Objects::nonNull)
                .toList();

        return ThingAccessResponse.from(
                found,
                accounts.findPeople(accountIds),
                closedThings.find(accountId, kind).contains(itemId),
                copyRules.findOff(accountId, List.of(itemId)).isEmpty(),
                findCollectionsWith(accountId, kind, itemId));
    }

    @Operation(
            summary = "Decide what others can do with my thing",
            description =
                    "canBeCopied is the button \"Save to my VeryPlace\". In a collection, it also counts for the things in it."
                            + " Copies that people saved before stay with them.")
    @ApiErrors({SharedThingNotFoundException.class, TooManyRequestsException.class})
    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeThing(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @Valid @RequestBody ChangeThingAccessRequest request) {

        limits.checkChange(accountId);
        people.checkOwner(accountId, kind, itemId);
        copyRules.change(accountId, kind, itemId, request.canBeCopied());
    }

    @Operation(
            summary = "Show who works on a thing of somebody else",
            description =
                    "Only for somebody in the list who can edit the thing. It shows names, and never the email of an"
                            + " invitation.")
    @ApiErrors({SharedThingNotFoundException.class, RightTooLowException.class})
    @GetMapping("/others")
    OtherPeopleResponse showOthers(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {

        OthersWithAccess others = people.findOthers(accountId, kind, itemId);
        List<UUID> accountIds = Stream.concat(
                        Stream.of(others.ownerId()), others.people().stream().map(AccessPerson::accountId))
                .toList();

        return OtherPeopleResponse.from(others, accountId, accounts.findPeople(accountIds));
    }

    @Operation(
            summary = "Give somebody access to my thing",
            description =
                    "Up to 50 people for each thing. Somebody who has access already gets the new right. In a collection, the"
                            + " right also counts for the things in it, except private ones. An invitation by email works for"
                            + " an account with exactly this confirmed email, and ends after 30 days when nobody opens the"
                            + " thing. The answer never shows if this account exists.")
    @ApiErrors({
        SharedThingNotFoundException.class,
        UsernameNotFoundException.class,
        RightNotPossibleException.class,
        OwnAccessException.class,
        TooManyPeopleException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/people")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void addPerson(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @Valid @RequestBody AddPersonRequest request) {
        limits.checkNew(accountId);

        if (request.email() == null) {
            people.add(accountId, kind, itemId, request.username(), request.right());
        } else {
            accounts.findById(accountId).ifPresent(invitations::check);
            people.invite(accountId, kind, itemId, request.email(), request.right());
        }
    }

    @Operation(summary = "Change what somebody can do with my thing", description = "It counts at once.")
    @ApiErrors({
        SharedThingNotFoundException.class,
        PersonNotInListException.class,
        RightNotPossibleException.class,
        TooManyRequestsException.class
    })
    @PatchMapping("/people/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePerson(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID personId,
            @Valid @RequestBody ChangePersonRequest request) {
        limits.checkChange(accountId);

        people.change(accountId, kind, itemId, personId, request.right());
    }

    @Operation(
            summary = "Take access away from somebody",
            description = "It counts at once, also in a page that is open. The person hears nothing.")
    @ApiErrors({SharedThingNotFoundException.class, PersonNotInListException.class})
    @DeleteMapping("/people/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removePerson(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID personId) {
        people.takeAway(accountId, kind, itemId, personId);
    }

    @Operation(
            summary = "Give access back to somebody",
            description = "For a click by mistake. The person has the same right as before, and gets no new email.")
    @ApiErrors({SharedThingNotFoundException.class, PersonNotInListException.class, TooManyPeopleException.class})
    @PostMapping("/people/{personId}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void bringPersonBack(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable AccessKind kind,
            @PathVariable UUID itemId,
            @PathVariable UUID personId) {
        people.bringBack(accountId, kind, itemId, personId);
    }

    /** Only the collections that somebody else can open. */
    private List<ThroughCollection> findCollectionsWith(UUID accountId, AccessKind kind, UUID itemId) {
        if (kind == AccessKind.COLLECTION) {
            return List.of();
        }

        return things.describeCollectionsWith(accountId, kind, itemId).stream()
                .map(collection -> ThroughCollection.from(
                        collection,
                        people.findPeople(accountId, AccessKind.COLLECTION, collection.id())
                                .size()))
                .filter(collection -> collection.people() > 0 || collection.hasLink())
                .toList();
    }
}
