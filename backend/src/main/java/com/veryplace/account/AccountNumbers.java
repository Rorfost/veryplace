package com.veryplace.account;

/**
 * How many accounts there are. Each account is only in one of the numbers {@code users}, {@code waiting},
 * {@code blocked} and {@code deleted}.
 *
 * @param users accounts with a confirmed email
 * @param newUsers how many of them signed up a short time ago
 * @param loggedIn how many of them have a login that still works, on any device
 * @param activeToday how many opened VeryPlace since midnight UTC
 * @param activeInSevenDays together with today. The same is true for the 30 days
 * @param waiting somebody signed up, but did not confirm the email yet
 * @param blocked by the admin
 * @param deleted by their owner or by the admin. An owner can restore the account for 30 days
 */
public record AccountNumbers(
        long users,
        long newUsers,
        long loggedIn,
        long activeToday,
        long activeInSevenDays,
        long activeInThirtyDays,
        long waiting,
        long blocked,
        long deleted) {}
