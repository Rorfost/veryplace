package com.veryplace.notes.internal.service;

import com.veryplace.notes.NoteStatistics;
import com.veryplace.notes.UserNoteNumbers;
import com.veryplace.notes.internal.persistence.NoteRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultNoteStatistics implements NoteStatistics {

    private final NoteRepository notes;

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return notes.count();
    }

    @Override
    @Transactional(readOnly = true)
    public UserNoteNumbers countOf(UUID accountId) {
        return new UserNoteNumbers(notes.countByAccountId(accountId), notes.countInTheTrashOf(accountId));
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew(Instant from, Instant to) {
        return notes.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to);
    }
}
