package com.veryplace.account.internal.settings;

import com.veryplace.account.internal.persistence.Theme;

/** A setting that the request does not have stays the same. */
record UpdateSettingsRequest(Theme theme) {}
