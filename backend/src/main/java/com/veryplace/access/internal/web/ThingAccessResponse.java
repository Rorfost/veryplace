package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.Person;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has access to one of my things.
 *
 * @param people in the order in which they came. Somebody whose account does not work now is missing
 */
record ThingAccessResponse(List<PersonWithAccess> people) {

    static ThingAccessResponse from(List<AccessPerson> people, Map<UUID, Person> profiles) {
        return new ThingAccessResponse(people.stream()
                .filter(person -> profiles.containsKey(person.accountId()))
                .map(person -> new PersonWithAccess(
                        person.id(), profiles.get(person.accountId()), person.right(), person.givenAt()))
                .toList());
    }

    /** @param id only for this place in the list */
    record PersonWithAccess(UUID id, Person person, Right right, Instant givenAt) {}
}
