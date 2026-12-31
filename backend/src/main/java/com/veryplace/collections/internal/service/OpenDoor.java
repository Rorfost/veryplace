package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import java.time.Instant;
import java.util.UUID;

/**
 * Something of a user that other people can open, or that the user closed for a while.
 *
 * @param name can be empty, such as for a note without words
 * @param hasLink true when everybody with the link can open it
 * @param links how many links to it work now, without the one that collects
 * @param collects true when people with a link can add things to this collection
 * @param canVisitorsEdit true when they can also edit it, with a login
 * @param people how many are in the list
 * @param sharedAt the last time when the link or a person came
 */
public record OpenDoor(
        AccessKind kind,
        UUID itemId,
        String name,
        boolean hasLink,
        int links,
        boolean collects,
        boolean canVisitorsEdit,
        int people,
        boolean isClosed,
        Instant sharedAt) {}
