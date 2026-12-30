package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.Work;
import com.veryplace.collections.internal.persistence.WorkState;
import com.veryplace.collections.internal.service.MyWork;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** @param work the newest is first. Finished things are in it too */
record MyWorkResponse(List<MyWorkItemResponse> work) {

    static MyWorkResponse from(List<MyWork> found) {
        return new MyWorkResponse(found.stream().map(MyWorkItemResponse::from).toList());
    }

    /**
     * @param path the page of the collection on our website
     * @param collectionOwner empty in an own collection
     * @param givenBy who gave it to me. Empty when I took it
     * @param untilDay for a task, its own date
     * @param remindAt only I see it
     */
    record MyWorkItemResponse(
            UUID id,
            ThingKind kind,
            @Schema(nullable = true) String name,
            String collectionName,
            String path,
            @Schema(nullable = true) Person collectionOwner,
            @Schema(nullable = true) Person givenBy,
            @Schema(nullable = true) LocalDate untilDay,
            WorkState state,
            boolean isDone,
            @Schema(nullable = true) String note,
            @Schema(nullable = true) String answer,
            @Schema(nullable = true) Instant remindAt,
            Instant takenAt) {

        static MyWorkItemResponse from(MyWork found) {
            Work work = found.work();

            return new MyWorkItemResponse(
                    work.id(),
                    found.thing().kind(),
                    found.thing().name(),
                    found.collectionName(),
                    found.path(),
                    found.owner(),
                    found.givenBy(),
                    found.untilDay(),
                    work.state(),
                    found.isDone(),
                    work.note(),
                    work.answer(),
                    work.remindAt(),
                    work.takenAt());
        }
    }
}
