package com.veryplace.account.internal.block;

import java.util.UUID;

/** The admin blocked this account, and its owner needs to know why. */
record AccountBlocked(UUID accountId) {}
