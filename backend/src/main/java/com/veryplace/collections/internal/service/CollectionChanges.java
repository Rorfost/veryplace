package com.veryplace.collections.internal.service;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.internal.persistence.CollectionLook;
import java.util.Optional;

/**
 * {@code null} changes nothing.
 *
 * @param description an empty one removes the description
 * @param showsOwner visitors see the name of the owner
 * @param hasSteps everybody can tick off the things, alone
 * @param coverPattern takes the place of every cover from before. An empty one removes the cover
 */
public record CollectionChanges(
        String name,
        Optional<String> description,
        Boolean showsOwner,
        Boolean hasSteps,
        CollectionLook look,
        Optional<CoverPattern> coverPattern) {}
