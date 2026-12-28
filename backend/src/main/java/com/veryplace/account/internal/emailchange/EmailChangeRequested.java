package com.veryplace.account.internal.emailchange;

import java.util.UUID;

/** The user wants a new email, and its inbox needs a link. */
record EmailChangeRequested(UUID accountId) {}
