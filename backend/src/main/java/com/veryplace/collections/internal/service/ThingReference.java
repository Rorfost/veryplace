package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import java.util.UUID;

/** Something that a user wants to put into a collection. */
public record ThingReference(ThingKind kind, UUID id) {}
