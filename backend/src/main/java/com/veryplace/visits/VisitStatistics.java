package com.veryplace.visits;

import java.time.LocalDate;

/** The numbers of the visits, for the module {@code admin}. */
public interface VisitStatistics {

    VisitNumbers count();

    /** @param day in UTC. The answer is {@code null} for a day before we started to count */
    Long countOn(LocalDate day);

    /** @param firstDay in UTC */
    VisitParts findParts(LocalDate firstDay);
}
