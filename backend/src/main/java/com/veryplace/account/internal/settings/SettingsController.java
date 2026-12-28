package com.veryplace.account.internal.settings;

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
@RequestMapping("/api/v1/accounts/me/settings")
@RequiredArgsConstructor
class SettingsController {

    private final SettingsService settings;

    @Operation(
            summary = "Show the settings of the user who is logged in",
            description = "A setting is null until the user chooses something. Without a theme, the pages use the theme"
                    + " of the device.")
    @GetMapping
    SettingsResponse showMySettings(@AuthenticationPrincipal UUID accountId) {
        return settings.show(accountId);
    }

    @Operation(
            summary = "Change the settings of the user who is logged in",
            description = "Changes only the settings that you send. The answer is all settings after the change.")
    @PatchMapping
    SettingsResponse changeMySettings(
            @AuthenticationPrincipal UUID accountId, @Valid @RequestBody UpdateSettingsRequest request) {
        return settings.change(accountId, request);
    }
}
