package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.access.internal.service.AccessLimits;
import com.veryplace.access.internal.service.OwnAccessException;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.access.internal.service.PersonNotInListException;
import com.veryplace.access.internal.service.RightNotPossibleException;
import com.veryplace.access.internal.service.SharedThingNotFoundException;
import com.veryplace.access.internal.service.TooManyPeopleException;
import com.veryplace.access.internal.service.UsernameNotFoundException;
import com.veryplace.account.AccountService;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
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

    @Operation(summary = "Show who has access to my thing", description = "Only its owner can see this.")
    @ApiErrors(SharedThingNotFoundException.class)
    @GetMapping
    ThingAccessResponse showPeople(
            @AuthenticationPrincipal UUID accountId, @PathVariable AccessKind kind, @PathVariable UUID itemId) {
        List<AccessPerson> found = people.findPeople(accountId, kind, itemId);

        return ThingAccessResponse.from(
                found,
                accounts.findPeople(found.stream().map(AccessPerson::accountId).toList()));
    }

    @Operation(
            summary = "Give somebody access to my thing",
            description =
                    "Up to 50 people for each thing. Somebody who has access already gets the new right. In a collection, the"
                            + " right also counts for the things in it, except private ones.")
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

        people.add(accountId, kind, itemId, request.username(), request.right());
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
}
