package com.veryplace.access;

import java.util.UUID;

/**
 * Somebody does not want to get anything from a person anymore. It happens in the same transaction.
 *
 * @param personId who is blocked now
 */
public record PersonBlocked(UUID accountId, UUID personId) {}
