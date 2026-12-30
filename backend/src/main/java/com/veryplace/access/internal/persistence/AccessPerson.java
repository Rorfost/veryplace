package com.veryplace.access.internal.persistence;

import com.veryplace.access.Right;
import java.time.Instant;
import java.util.UUID;

/**
 * One person in the list of a thing.
 *
 * @param id only for this place in the list, so nobody sees the ID of the account
 */
public record AccessPerson(UUID id, UUID accountId, Right right, Instant givenAt) {}
