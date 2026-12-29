package com.veryplace.collections.internal.persistence;

import java.util.UUID;

/** A heading between the things of a collection, such as "Day 1". */
public record Section(UUID id, String title) {}
