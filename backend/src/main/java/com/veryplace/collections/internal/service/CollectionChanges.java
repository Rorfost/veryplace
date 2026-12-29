package com.veryplace.collections.internal.service;

import java.util.Optional;

/**
 * {@code null} changes nothing.
 *
 * @param description an empty one removes the description
 * @param showsOwner visitors see the name of the owner
 * @param hasSteps everybody can tick off the things, alone
 */
public record CollectionChanges(String name, Optional<String> description, Boolean showsOwner, Boolean hasSteps) {}
