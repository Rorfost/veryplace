package com.veryplace.collections.internal.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;
import java.util.UUID;

/**
 * A field that the request does not have stays the same.
 *
 * @param afterPlaceId moves the thing right behind this place. {@code null} moves it to the start
 */
record UpdatePlaceRequest(@Schema(nullable = true) Optional<UUID> afterPlaceId) {}
