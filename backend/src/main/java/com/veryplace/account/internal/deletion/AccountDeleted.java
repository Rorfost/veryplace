package com.veryplace.account.internal.deletion;

import java.util.UUID;

/** The owner deleted this account, and needs an email with the link to restore it. */
record AccountDeleted(UUID accountId) {}
