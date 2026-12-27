package com.veryplace.notes.internal.service;

import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.tags.TagDeleted;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Takes a deleted tag off all notes. */
@Component
@RequiredArgsConstructor
class DeletedTags {

    private final NoteRepository notes;

    /** In the same transaction. So a note never has a tag that is gone. */
    @EventListener
    void takeOffAllNotes(TagDeleted event) {
        notes.takeTagOffAllNotes(event.tagId());
    }
}
