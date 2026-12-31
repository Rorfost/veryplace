package com.veryplace.visits;

/**
 * How often a browser opened VeryPlace. Reloading a page or going to the next one is still the same visit.
 *
 * @param today since midnight UTC
 * @param lastSevenDays together with today. The same is true for the 30 days
 * @param all since we started to count
 */
public record VisitNumbers(long today, long lastSevenDays, long lastThirtyDays, long all) {}
