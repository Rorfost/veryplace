package com.veryplace.sharing;

import java.time.Instant;
import java.util.UUID;

/**
 * Something new that a user shares.
 *
 * @param id keep it together with the content
 * @param path the public link without the domain, such as "/s/k7m2xq9r" or "/s/raj/my-trip"
 */
public record SharedItem(UUID id, String path, Instant createdAt) {}
