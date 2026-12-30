package com.veryplace.admin.internal.numbers;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * The totals of the whole app for one day in UTC. A number is empty when we do not know it.
 *
 * @param newUsers people who confirmed a new account
 * @param startedUsers how many of these new users saved or shared something in their first 24 hours
 * @param returnedUsers how many of these new users came back on one of the next 7 days
 * @param newItems everything that people shared, also without an account
 * @param opens how often people opened something
 * @param trafficBytes uploads and downloads of files
 * @param storageBytes the space for files and photos at the end of the day
 * @param databaseBytes the size of the database at the end of the day
 * @param visits how often a browser opened VeryPlace
 * @param activeUsers how many users opened VeryPlace
 * @param newCollections the things that users made on this day and did not delete until we counted. The same is true for the next four
 */
record DayNumbersResponse(
        LocalDate day,
        @Schema(nullable = true) Long newUsers,
        @Schema(nullable = true) Long startedUsers,
        @Schema(nullable = true) Long returnedUsers,
        @Schema(nullable = true) Long newItems,
        @Schema(nullable = true) Long opens,
        @Schema(nullable = true) Long trafficBytes,
        @Schema(nullable = true) Long storageBytes,
        @Schema(nullable = true) Long databaseBytes,
        @Schema(nullable = true) Long visits,
        @Schema(nullable = true) Long activeUsers,
        @Schema(nullable = true) Long newCollections,
        @Schema(nullable = true) Long newNotes,
        @Schema(nullable = true) Long newFiles,
        @Schema(nullable = true) Long newTasks,
        @Schema(nullable = true) Long newBookmarks) {

    static DayNumbersResponse unknown(LocalDate day) {
        return new DayNumbersResponse(
                day, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }
}
