package com.veryplace.account.internal.deletion;

import java.util.UUID;

/** The admin deleted this account, and its owner needs to know it. */
record AccountDeletedByUs(UUID accountId) {}
