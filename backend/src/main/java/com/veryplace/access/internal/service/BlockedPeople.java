package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessBlockRepository;
import com.veryplace.access.internal.persistence.BlockedPerson;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The people from whom a user does not want to get anything. {@link SharedWithMeService} adds them. */
@Service
@RequiredArgsConstructor
public class BlockedPeople {

    private final AccessBlockRepository blocks;

    @Transactional(readOnly = true)
    public List<BlockedPerson> find(UUID accountId) {
        return blocks.findAll(accountId);
    }

    @Transactional
    public void unblock(UUID accountId, UUID id) {
        if (!blocks.unblock(accountId, id)) {
            throw new PersonNotBlockedException();
        }
    }
}
