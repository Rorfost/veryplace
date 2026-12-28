package com.veryplace.admin.internal.numbers;

import com.veryplace.feedback.HandledReports;
import java.util.List;

/**
 * @param days one entry for each day, the oldest first. The last one is today, so it still grows
 * @param reports how fast we decided about reports in these days
 */
record DailyNumbersResponse(List<DayNumbersResponse> days, HandledReports reports) {}
