package com.veryplace.access.internal.web;

import com.veryplace.access.internal.persistence.BlockedPerson;
import com.veryplace.access.internal.service.BlockedPeople;
import com.veryplace.access.internal.service.PersonNotBlockedException;
import com.veryplace.account.AccountService;
import com.veryplace.common.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/blocked-people")
@RequiredArgsConstructor
class BlockedPeopleController {

    private final BlockedPeople blocked;
    private final AccountService accounts;

    @Operation(
            summary = "Show the people who I blocked",
            description = "The newest is first. Somebody whose account does not work now is missing.")
    @GetMapping
    BlockedPeopleResponse showBlockedPeople(@AuthenticationPrincipal UUID accountId) {
        List<BlockedPerson> found = blocked.find(accountId);

        return BlockedPeopleResponse.from(
                found,
                accounts.findPeople(found.stream().map(BlockedPerson::blockedId).toList()));
    }

    @Operation(summary = "Unblock a person", description = "What this person shares with me is in my list again.")
    @ApiErrors(PersonNotBlockedException.class)
    @DeleteMapping("/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unblockPerson(@AuthenticationPrincipal UUID accountId, @PathVariable UUID blockId) {
        blocked.unblock(accountId, blockId);
    }
}
