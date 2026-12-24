package com.veryplace.account.internal.passwordreset;

import java.util.UUID;

/** Someone forgot the password of this account, and it needs a new link. */
record PasswordResetRequested(UUID accountId) {}
