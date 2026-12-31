package com.veryplace.account.internal.settings;

import com.veryplace.account.internal.persistence.Theme;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.ZoneId;

/**
 * @param theme empty until the user chooses one. The pages then use the theme of the device
 * @param timeZone empty until the website or the user sends one. Until then, all times are in UTC
 * @param developerMode shows the pages for developers. Off until the user finds it in the settings
 */
record SettingsResponse(
        @Schema(nullable = true) Theme theme,

        @Schema(type = "string", example = "Asia/Kolkata", nullable = true)
        ZoneId timeZone,

        boolean developerMode) {}
