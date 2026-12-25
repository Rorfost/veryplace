package com.veryplace.common;

import java.time.Instant;
import java.util.UUID;

/**
 * One browser where a user is logged in.
 *
 * @param id safe to show. It is not the secret ID in the cookie
 * @param browser such as "Chrome". Null when we do not know it
 * @param system such as "Windows". Null when we do not know it
 * @param isCurrent true for the browser that sent this request
 */
public record LoginSession(UUID id, String browser, String system, Instant lastUsedAt, boolean isCurrent) {}
