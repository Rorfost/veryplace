package com.veryplace.collections.internal.persistence;

/**
 * How other people can add things to a collection with a link.
 *
 * @param showsThings people who add something see the names of everything in the collection
 * @param maxThings for each person
 */
public record CollectingRules(boolean needsLogin, boolean showsThings, int maxThings) {

    public static final int MOST_THINGS = 50;

    /** Until the owner chooses something else. */
    public static final CollectingRules DEFAULT = new CollectingRules(false, false, 10);
}
