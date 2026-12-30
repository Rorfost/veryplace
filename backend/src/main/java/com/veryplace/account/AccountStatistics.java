package com.veryplace.account;

import java.time.Instant;
import java.time.LocalDate;

/** The numbers of all accounts together, for the module {@code admin}. */
public interface AccountStatistics {

    /** @param since from when on a user is new */
    AccountNumbers count(Instant since);

    /** Everybody who confirmed a new account in this time, also when the account is gone by now. */
    long countNew(Instant from, Instant to);

    /**
     * How many users opened VeryPlace on this day.
     *
     * @param day in UTC. The answer is {@code null} for a day before we started to count
     */
    Long countActiveOn(LocalDate day);

    /**
     * How many of the new users of one day started to use VeryPlace: they saved or shared something in their first 24
     * hours.
     *
     * @param day in UTC. It must be over for at least one day
     */
    long countUsersWhoStarted(LocalDate day);

    /**
     * How many of the new users of one day used VeryPlace again on a later day.
     *
     * @param day in UTC. Ask when the next 7 days are over, because we only know the last day of each user
     */
    long countUsersWhoCameBack(LocalDate day);
}
