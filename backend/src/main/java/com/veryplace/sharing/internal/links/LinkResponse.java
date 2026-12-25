package com.veryplace.sharing.internal.links;

import java.time.Instant;
import java.util.UUID;

/**
 * A short link of the user who is logged in.
 *
 * @param shortUrl the address that people share
 * @param targetUrl the page that it opens
 */
record LinkResponse(UUID id, String shortUrl, String targetUrl, Instant createdAt) {}
