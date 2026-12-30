package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.CopyRuleRepository;
import com.veryplace.common.ItemsDeleted;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Forgets the people of a thing that is gone for good. A thing in the trash keeps them, so a restore brings them back. */
@Component
@RequiredArgsConstructor
class DeletedAccess {

    private final AccessPeopleRepository people;
    private final CopyRuleRepository copyRules;

    @EventListener
    void forget(ItemsDeleted event) {
        people.deleteAllOf(event.accountId(), event.itemIds());
        copyRules.delete(event.accountId(), event.itemIds());
    }
}
