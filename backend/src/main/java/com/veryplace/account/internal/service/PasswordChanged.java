package com.veryplace.account.internal.service;

import java.util.UUID;

/** The owner should know about it, in case it was someone else. */
record PasswordChanged(UUID accountId) {}
