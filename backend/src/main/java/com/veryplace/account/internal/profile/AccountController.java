package com.veryplace.account.internal.profile;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.account.internal.shared.AccountDeletedException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
class AccountController {

    private final AccountService accounts;
    private final ProfileService profiles;

    @Operation(
            summary = "Show the account of the user who is logged in",
            description = "The frontend also asks this to find out if the user is still logged in.")
    @GetMapping("/me")
    AccountResponse showMyAccount(@AuthenticationPrincipal UUID accountId) {
        Account account = accounts.findById(accountId).orElseThrow(AccountDeletedException::new);
        String username = profiles.findUsername(accountId).orElse(null);

        return new AccountResponse(
                account.id(), account.name(), account.email(), username, profiles.hasPassword(accountId));
    }

    @Operation(
            summary = "Change the account of the user who is logged in",
            description =
                    "Only the name can change here. The username has its own address. The answer is the account after the change.")
    @PatchMapping("/me")
    AccountResponse updateMyAccount(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody UpdateAccountRequest request) {
        profiles.rename(accountId, request.name());

        return showMyAccount(accountId);
    }
}
