package com.veryplace.account.internal.username;

import java.util.UUID;

/** The admin took the current username of this account away, so its owner needs a new one. */
record UsernameRemoved(UUID accountId) {}
