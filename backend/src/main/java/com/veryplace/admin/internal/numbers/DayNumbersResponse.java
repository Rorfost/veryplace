package com.veryplace.admin.internal.numbers;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * The totals of the whole app for one day in UTC. A number is empty when we do not know it.
 *
 * @param newUsers people who confirmed a new account
 * @param newItems everything that people shared, also without an account
 * @param opens how often people opened something
 * @param trafficBytes uploads and downloads of files
 * @param storageBytes the space for files and photos at the end of the day
 * @param databaseBytes the size of the database at the end of the day
 */
record DayNumbersResponse(
        LocalDate day,
        @Schema(nullable = true) Long newUsers,
        @Schema(nullable = true) Long newItems,
        @Schema(nullable = true) Long opens,
        @Schema(nullable = true) Long trafficBytes,
        @Schema(nullable = true) Long storageBytes,
        @Schema(nullable = true) Long databaseBytes) {

    static DayNumbersResponse unknown(LocalDate day) {
        return new DayNumbersResponse(day, null, null, null, null, null, null);
    }
}
