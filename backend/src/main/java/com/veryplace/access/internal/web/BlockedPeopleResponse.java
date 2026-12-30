package com.veryplace.access.internal.web;

import com.veryplace.access.internal.persistence.BlockedPerson;
import com.veryplace.account.Person;
import java.util.List;
import java.util.Map;
import java.util.UUID;

record BlockedPeopleResponse(List<Block> people) {

    static BlockedPeopleResponse from(List<BlockedPerson> blocks, Map<UUID, Person> profiles) {
        return new BlockedPeopleResponse(blocks.stream()
                .filter(block -> profiles.containsKey(block.blockedId()))
                .map(block -> new Block(block.id(), profiles.get(block.blockedId())))
                .toList());
    }

    /** @param id only for this place in the list */
    record Block(UUID id, Person person) {}
}
