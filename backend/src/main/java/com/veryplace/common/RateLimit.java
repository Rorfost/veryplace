package com.veryplace.common;

import java.time.Duration;

/**
 * How often one person may do something. Each module creates its own limits.
 *
 * <p>Tries come back one by one. With 30 per hour, one new try comes back every 2 minutes.
 *
 * @param name must be different for every limit, such as {@code sign-up}
 */
public record RateLimit(String name, int times, Duration period) {}
