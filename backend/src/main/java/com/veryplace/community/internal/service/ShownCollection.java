package com.veryplace.community.internal.service;

import com.veryplace.collections.PublicCollection;
import com.veryplace.community.internal.persistence.ReactionNumbers;
import com.veryplace.profiles.PublicPerson;

/**
 * A public collection with its author, for one reader.
 *
 * @param isThanked the reader said thank you. Always false without a login
 * @param isMine the reader is the author
 */
public record ShownCollection(
        PublicCollection collection, PublicPerson author, ReactionNumbers numbers, boolean isThanked, boolean isMine) {}
