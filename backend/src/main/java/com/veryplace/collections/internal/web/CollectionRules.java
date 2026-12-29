package com.veryplace.collections.internal.web;

/** The limits for what a user types. The database has them too. */
final class CollectionRules {

    static final int MAX_NAME = 80;
    static final String NAME_MESSAGE = "must have at most 80 characters";

    static final int MAX_DESCRIPTION = 1000;
    static final String DESCRIPTION_MESSAGE = "must have at most 1,000 characters";

    private CollectionRules() {}
}
