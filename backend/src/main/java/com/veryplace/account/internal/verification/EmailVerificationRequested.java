package com.veryplace.account.internal.verification;

import java.util.UUID;

/** The account needs a new confirmation link. */
public record EmailVerificationRequested(UUID accountId) {}
