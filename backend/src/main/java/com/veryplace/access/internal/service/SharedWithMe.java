package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.Person;
import java.util.List;
import java.util.UUID;

/**
 * One page of what other people share with a user.
 *
 * @param next where the next page starts. {@code null} on the last page
 */
public record SharedWithMe(List<SharedThing> things, UUID next) {

    /** @param name can be empty, such as for a note without words */
    public record SharedThing(AccessPerson access, String name, Person owner) {}
}
