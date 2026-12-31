package com.veryplace.collections.internal.web;

import com.veryplace.account.Person;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.internal.persistence.Taking;
import com.veryplace.collections.internal.persistence.Work;
import com.veryplace.collections.internal.persistence.WorkState;
import com.veryplace.collections.internal.service.CollectionWork;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Who does what in a collection, with nothing that the user who asks may not know.
 *
 * @param taking OFF when only the owner and editors give work. SECRET and SECRET_COUNT are a wish list
 * @param tellsDone the owner gets one email each day. Always false for everybody else
 * @param canTake I can take a free thing
 * @param canManage I can give work, tick it and take it away
 * @param isHidden I see what is taken only with a login
 * @param people to whom I can give work. Empty when I cannot do it
 */
record WorkResponse(
        Taking taking,
        boolean checksWork,
        boolean tellsDone,
        boolean canTake,
        boolean canManage,
        boolean isHidden,
        List<CandidateResponse> people,
        List<WorkOnThingResponse> places) {

    static WorkResponse from(CollectionWork found, OpenCollection me) {
        return new WorkResponse(
                found.rules().taking(),
                found.rules().checksWork(),
                me.isOwner() && found.rules().tellsDone(),
                found.canTake(),
                found.canManage(),
                found.isHidden(),
                found.people().stream()
                        .map(person -> new CandidateResponse(person.personId(), person.person(), person.isMe()))
                        .toList(),
                found.places().stream().map(WorkOnThingResponse::from).toList());
    }

    /** @param personId the place in the list of people. Empty for the owner */
    record CandidateResponse(@Schema(nullable = true) UUID personId, Person person, boolean isMe) {}

    /**
     * @param places how many people can take the thing
     * @param untilDay for a task, its own date
     * @param taken how many people have it. Empty when I may not know it, such as in my own wish list
     * @param isDone everything about the thing is finished
     */
    record WorkOnThingResponse(
            UUID placeId,
            int places,
            @Schema(nullable = true) LocalDate untilDay,
            @Schema(nullable = true) Integer taken,
            boolean isDone,
            List<WorkerResponse> workers) {

        static WorkOnThingResponse from(CollectionWork.WorkOnThing found) {
            return new WorkOnThingResponse(
                    found.placeId(),
                    found.places(),
                    found.untilDay(),
                    found.taken(),
                    found.isDone(),
                    found.workers().stream().map(WorkerResponse::from).toList());
        }
    }

    /**
     * @param person empty for myself, and for somebody who left VeryPlace
     * @param note from the person who gave it. Only for this person and for the ones who give work
     * @param answer what is missing. For the same people
     */
    record WorkerResponse(
            UUID id,
            boolean isMe,
            @Schema(nullable = true) Person person,
            WorkState state,
            @Schema(nullable = true) String note,
            @Schema(nullable = true) String answer,
            Instant takenAt,
            @Schema(nullable = true) Instant doneAt) {

        static WorkerResponse from(CollectionWork.Worker worker) {
            Work work = worker.work();

            return new WorkerResponse(
                    work.id(),
                    worker.isMe(),
                    worker.person(),
                    work.state(),
                    worker.canSeeWords() ? work.note() : null,
                    worker.canSeeWords() ? work.answer() : null,
                    work.takenAt(),
                    work.doneAt());
        }
    }
}
