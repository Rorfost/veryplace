package com.veryplace.account.internal.service;

import java.util.UUID;

/** Someone can now open an older account with Google. The owner should know about it, in case it was someone else. */
record GoogleLoginAdded(UUID accountId) {}
