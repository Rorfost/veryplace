package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import com.veryplace.access.ThingDirectory.CollectionWithThing;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.Person;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has access to one of my things.
 *
 * @param people in the order in which they came. Somebody whose account does not work now is missing
 * @param isClosed true when I closed the thing for all others. Then nobody of them can open it
 * @param canBeCopied everybody who can open the thing can save an own copy of it
 * @param through other people can open the thing through these collections too
 */
record ThingAccessResponse(
        List<PersonWithAccess> people, boolean isClosed, boolean canBeCopied, List<ThroughCollection> through) {

    static ThingAccessResponse from(
            List<AccessPerson> people,
            Map<UUID, Person> profiles,
            boolean isClosed,
            boolean canBeCopied,
            List<ThroughCollection> through) {
        return new ThingAccessResponse(
                people.stream()
                        .filter(person -> person.email() != null || profiles.containsKey(person.accountId()))
                        .map(person -> new PersonWithAccess(
                                person.id(),
                                person.email() == null ? profiles.get(person.accountId()) : null,
                                person.email(),
                                person.right(),
                                person.cameWithLink(),
                                person.givenAt()))
                        .toList(),
                isClosed,
                canBeCopied,
                through);
    }

    /**
     * @param id only for this place in the list
     * @param person empty for an invitation by email that nobody opened yet
     * @param email as the owner typed it, only for such an invitation. It ends after 30 days
     * @param cameWithLink true for somebody who opened the link with "Can edit"
     */
    record PersonWithAccess(
            UUID id,
            @Schema(nullable = true) Person person,
            @Schema(nullable = true) String email,
            Right right,
            boolean cameWithLink,
            Instant givenAt) {}

    /**
     * @param people how many people the owner added to this collection
     * @param hasLink true when everybody with the link can open the collection
     */
    record ThroughCollection(UUID id, String name, int people, boolean hasLink) {

        static ThroughCollection from(CollectionWithThing collection, int people) {
            return new ThroughCollection(collection.id(), collection.name(), people, collection.hasLink());
        }
    }
}
