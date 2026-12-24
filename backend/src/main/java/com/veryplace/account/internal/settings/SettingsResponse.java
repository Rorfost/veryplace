package com.veryplace.account.internal.settings;

import com.veryplace.account.internal.persistence.Theme;
import io.swagger.v3.oas.annotations.media.Schema;

/** @param theme empty until the user chooses one. The pages then use the theme of the device */
record SettingsResponse(@Schema(nullable = true) Theme theme) {}
