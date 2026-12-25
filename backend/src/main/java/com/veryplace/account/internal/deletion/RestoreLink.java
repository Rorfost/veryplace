package com.veryplace.account.internal.deletion;

import com.veryplace.account.internal.shared.EmailLink;
import java.time.Instant;

/** @param validUntil after this moment, nobody can restore the account */
record RestoreLink(EmailLink link, Instant validUntil) {}
