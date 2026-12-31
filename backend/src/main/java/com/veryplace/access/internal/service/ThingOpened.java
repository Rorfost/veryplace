package com.veryplace.access.internal.service;

import java.util.List;
import java.util.UUID;

/**
 * Somebody opened a thing for the first time.
 *
 * @param personIds the places in the lists that gave the access
 */
record ThingOpened(UUID accountId, List<UUID> personIds) {}
