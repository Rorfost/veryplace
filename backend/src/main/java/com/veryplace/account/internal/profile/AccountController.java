package com.veryplace.account.internal.profile;

import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.account.internal.google.GooglePhotos;
import com.veryplace.account.internal.photo.PhotoService;
import com.veryplace.account.internal.settings.SettingsService;
import com.veryplace.account.internal.shared.AccountDeletedException;
import com.veryplace.common.AdminAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpSession;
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
    private final PhotoService photos;
    private final GooglePhotos googlePhotos;
    private final AdminAccess admins;
    private final LastActiveDay lastActiveDay;
    private final SettingsService settings;

    @Operation(
            summary = "Show the account of the user who is logged in",
            description = "The frontend also asks this to find out if the user is still logged in.")
    @GetMapping("/me")
    AccountResponse showMyAccount(
            @AuthenticationPrincipal UUID accountId, @Parameter(hidden = true) HttpSession session) {
        Account account = accounts.findById(accountId).orElseThrow(AccountDeletedException::new);
        String username = profiles.findUsername(accountId).orElse(null);
        boolean isAdmin = admins.isAdmin(accountId);
        lastActiveDay.remember(accountId, session);

        return new AccountResponse(
                account.id(),
                account.name(),
                account.email(),
                username,
                profiles.hasPassword(accountId),
                photos.findAddress(accountId).orElse(null),
                photos.isOn(),
                photos.isOn() && googlePhotos.hasPhoto(session),
                isAdmin,
                isAdmin || settings.hasDeveloperMode(accountId));
    }

    @Operation(
            summary = "Change the account of the user who is logged in",
            description =
                    "Only the name can change here. The username has its own address. The answer is the account after the change.")
    @PatchMapping("/me")
    AccountResponse updateMyAccount(
            @AuthenticationPrincipal UUID accountId,
            @Valid @RequestBody UpdateAccountRequest request,
            @Parameter(hidden = true) HttpSession session) {
        profiles.rename(accountId, request.name());

        return showMyAccount(accountId, session);
    }
}
