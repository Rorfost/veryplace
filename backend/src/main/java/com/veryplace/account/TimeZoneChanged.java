package com.veryplace.account;

import java.time.ZoneId;
import java.util.UUID;

/**
 * A user has a new time zone. Everything that waits for a time of the day must move.
 *
 * <p>Use {@code @EventListener}, so this happens in the same transaction.
 */
public record TimeZoneChanged(UUID accountId, ZoneId timeZone) {}
