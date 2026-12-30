package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import com.veryplace.access.internal.service.OthersWithAccess;
import com.veryplace.account.Person;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who works together on a thing, for somebody who can edit it.
 *
 * @param people without the owner. An invitation by email that nobody opened yet is missing
 */
record OtherPeopleResponse(Person owner, List<OtherPerson> people) {

    static OtherPeopleResponse from(OthersWithAccess others, UUID accountId, Map<UUID, Person> profiles) {
        return new OtherPeopleResponse(
                profiles.get(others.ownerId()),
                others.people().stream()
                        .filter(person -> profiles.containsKey(person.accountId()))
                        .map(person -> new OtherPerson(
                                profiles.get(person.accountId()), person.right(), accountId.equals(person.accountId())))
                        .toList());
    }

    record OtherPerson(Person person, Right right, boolean isMe) {}
}
