package com.veryplace.access.internal.persistence;

import java.util.UUID;

/** @param id only for this place in the list, so nobody sees the ID of the account */
public record BlockedPerson(UUID id, UUID blockedId) {}
