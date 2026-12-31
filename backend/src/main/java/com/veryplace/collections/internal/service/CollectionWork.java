package com.veryplace.collections.internal.service;

import com.veryplace.account.Person;
import com.veryplace.collections.internal.persistence.Work;
import com.veryplace.collections.internal.persistence.WorkRules;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Who does what in a collection, for one person. It has only what this person may see.
 *
 * @param canTake this person can take a free thing
 * @param canManage the owner or an editor, who can give work and take it away
 * @param isHidden something can be taken, but this person sees it only with a login
 * @param people to whom this person can give work. Empty for everybody who cannot do it
 * @param places everything in the collection that others can see
 */
public record CollectionWork(
        WorkRules rules,
        boolean canTake,
        boolean canManage,
        boolean isHidden,
        List<Candidate> people,
        List<WorkOnThing> places) {

    /** @param personId the place in the list of people. {@code null} for the owner */
    public record Candidate(UUID personId, Person person, boolean isMe) {}

    /**
     * @param taken how many people have it. {@code null} for somebody who may not know it, such as the owner of a wish list
     * @param isDone everything about the thing is finished
     * @param workers only the ones that this person may see
     */
    public record WorkOnThing(
            UUID placeId, int places, LocalDate untilDay, Integer taken, boolean isDone, List<Worker> workers) {}

    /**
     * @param person {@code null} for myself, and for somebody who left
     * @param isMe the user who is logged in
     * @param canSeeWords the note and the answer are only for the person and for the ones who give work
     */
    public record Worker(Work work, Person person, boolean isMe, boolean canSeeWords) {}
}
