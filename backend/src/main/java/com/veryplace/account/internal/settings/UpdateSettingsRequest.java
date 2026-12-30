package com.veryplace.account.internal.settings;

import com.veryplace.account.internal.persistence.Theme;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.ZoneId;

/** A setting that the request does not have stays the same. */
record UpdateSettingsRequest(
        Theme theme,
        @Schema(type = "string", example = "Asia/Kolkata") ZoneId timeZone,
        Boolean developerMode) {}
