package com.veryplace.trash;

import java.time.Instant;
import java.util.UUID;

/** @param name what the owner knows the item by. Empty only when there is nothing to show, such as for an empty note */
public record TrashedItem(TrashKind kind, UUID id, String name, Instant deletedAt) {}
