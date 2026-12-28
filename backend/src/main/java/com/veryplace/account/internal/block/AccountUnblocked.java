package com.veryplace.account.internal.block;

import java.util.UUID;

/** The admin decided that this account works again. */
record AccountUnblocked(UUID accountId) {}
