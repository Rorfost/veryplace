package com.veryplace.tasks.internal.service;

import com.veryplace.tasks.TaskStatistics;
import com.veryplace.tasks.UserTaskNumbers;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultTaskStatistics implements TaskStatistics {

    private final TaskRepository tasks;

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return tasks.count();
    }

    @Override
    @Transactional(readOnly = true)
    public UserTaskNumbers countOf(UUID accountId) {
        return new UserTaskNumbers(tasks.countByAccountId(accountId), tasks.countInTheTrashOf(accountId));
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return tasks.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }
}
