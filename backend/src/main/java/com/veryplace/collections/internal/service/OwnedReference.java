package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.OwnedThing;
import java.util.UUID;

/** For a question to {@link com.veryplace.access.AccessService} when we do not have the thing itself. */
record OwnedReference(AccessKind accessKind, UUID getId, UUID getAccountId) implements OwnedThing {}
