package com.veryplace.collections.internal.service;

import com.veryplace.collections.CollectionStatistics;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultCollectionStatistics implements CollectionStatistics {

    private final CollectionRepository collections;

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return collections.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return collections.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }
}
