package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import java.util.UUID;

/** What I can open and edit with my account now. */
record JoinedThingResponse(AccessKind kind, UUID itemId) {}
