package com.veryplace.account.internal.service;

import java.util.UUID;

/** Someone tried to sign up with the email of this account, which is already confirmed or deleted. */
record SignUpRepeated(UUID accountId) {}
