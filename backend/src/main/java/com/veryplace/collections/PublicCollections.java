package com.veryplace.collections;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Collections that their owners published, so everybody can find them. Publishing is a decision of its own: a link alone
 * never makes a collection public.
 */
public interface PublicCollections {

    /** How many collections one user can publish. */
    int MAX = 50;

    /** @throws CollectionNotFoundException when it does not belong to this user */
    State findState(UUID ownerId, UUID collectionId);

    /**
     * Does nothing when it is published already.
     *
     * @throws CollectionNotFoundException when it does not belong to this user
     * @throws TooManyPublicCollectionsException after {@link #MAX}
     */
    void publish(UUID ownerId, UUID collectionId);

    /** The link stays as it is, so everybody who has it can still open the collection. */
    void withdraw(UUID ownerId, UUID collectionId);

    /**
     * The newest comes first. Also finds collections that not everybody can open now, see {@link PublicCollection#path}.
     *
     * @param after where this page starts. {@code null} for the first page
     */
    List<PublicCollection> findNewest(Filter filter, UUID after, int max);

    /** In no order. Leaves out the ones that are not published. */
    List<PublicCollection> findAmong(Collection<UUID> collectionIds);

    /**
     * @param isForEverybody its main link works for everybody, without a password or another rule
     */
    record State(boolean isPublished, boolean isForEverybody) {}

    /**
     * @param search words in the name or the description. {@code null} for all
     * @param namedOwner also finds everything of this user, because the words are the username. Can be {@code null}
     * @param owners only collections of these users. {@code null} for everybody
     */
    record Filter(String search, UUID namedOwner, Set<UUID> owners) {}
}
