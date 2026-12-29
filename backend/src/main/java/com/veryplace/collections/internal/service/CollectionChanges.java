package com.veryplace.collections.internal.service;

import java.util.Optional;

/**
 * {@code null} changes nothing.
 *
 * @param description an empty one removes the description
 */
public record CollectionChanges(String name, Optional<String> description) {}
