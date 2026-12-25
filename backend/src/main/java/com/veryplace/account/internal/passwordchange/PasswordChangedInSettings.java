package com.veryplace.account.internal.passwordchange;

import java.util.UUID;

/** A user who knows the old password chose a new one. */
record PasswordChangedInSettings(UUID accountId) {}
