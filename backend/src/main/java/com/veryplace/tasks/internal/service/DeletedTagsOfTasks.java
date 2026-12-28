package com.veryplace.tasks.internal.service;

import com.veryplace.tags.TagDeleted;
import com.veryplace.tasks.internal.persistence.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Takes a deleted tag off all tasks. */
@Component
@RequiredArgsConstructor
class DeletedTagsOfTasks {

    private final TaskRepository tasks;

    /** In the same transaction. So a task never has a tag that is gone. */
    @EventListener
    void takeOffAllTasks(TagDeleted event) {
        tasks.takeTagOffAllTasks(event.tagId());
    }
}
