package com.veryplace.account.internal.deletion;

import java.time.Instant;

/** @param restorableUntil until then, the owner can restore the account with the link in the email */
record DeleteAccountResponse(Instant restorableUntil) {}
