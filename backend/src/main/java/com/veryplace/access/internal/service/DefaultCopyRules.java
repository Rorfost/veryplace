package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.CopyRules;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.CopyRuleRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultCopyRules implements CopyRules {

    private final CopyRuleRepository rules;
    private final ThingDirectory things;

    @Override
    @Transactional
    public void change(UUID ownerId, AccessKind kind, UUID itemId, boolean isAllowed) {
        if (isAllowed) {
            rules.delete(ownerId, Set.of(itemId));
        } else {
            rules.turnOff(ownerId, kind, itemId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAllowed(UUID ownerId, AccessKind kind, UUID itemId) {
        Set<UUID> itemIds = new HashSet<>(Set.of(itemId));

        if (kind != AccessKind.COLLECTION) {
            itemIds.addAll(things.findCollectionsWith(ownerId, kind, itemId));
        }

        return rules.findOff(ownerId, itemIds).isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findOff(UUID ownerId, Collection<UUID> itemIds) {
        return rules.findOff(ownerId, itemIds);
    }
}
