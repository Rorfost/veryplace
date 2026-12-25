package com.veryplace.account.internal.deletion;

import java.util.UUID;

/** Someone tried to use this deleted account, so its owner may need a new link. */
record RestoreLinkRequested(UUID accountId) {}
