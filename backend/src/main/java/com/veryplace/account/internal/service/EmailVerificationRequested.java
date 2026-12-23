package com.veryplace.account.internal.service;

import java.util.UUID;

/** The account needs a new confirmation link. */
record EmailVerificationRequested(UUID accountId) {}
