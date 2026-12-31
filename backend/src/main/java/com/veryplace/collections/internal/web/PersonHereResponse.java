package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import java.util.UUID;

/**
 * Who did something in a collection.
 *
 * @param isMe the user who is logged in
 * @param person empty for myself, and for somebody who left VeryPlace
 */
record PersonHereResponse(
        boolean isMe, @Schema(nullable = true) Person person) {

    static PersonHereResponse from(UUID personId, UUID myId, Map<UUID, Person> people) {
        boolean isMe = myId.equals(personId);

        return new PersonHereResponse(isMe, isMe ? null : people.get(personId));
    }
}
