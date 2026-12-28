package com.veryplace.account.internal.emailchange;

import java.util.UUID;

/** The old inbox needs a link to undo it, in case it was someone else. */
record EmailChanged(UUID accountId) {}
