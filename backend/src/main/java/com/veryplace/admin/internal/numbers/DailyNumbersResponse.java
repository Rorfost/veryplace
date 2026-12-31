package com.veryplace.admin.internal.numbers;

import com.veryplace.feedback.HandledReports;
import com.veryplace.visits.VisitParts;
import java.util.List;

/**
 * @param days one entry for each day, the oldest first. The last one is today, so it still grows
 * @param visits where the visitors of these days arrived, where they came from and what they used
 * @param reports how fast we decided about reports in these days
 */
record DailyNumbersResponse(List<DayNumbersResponse> days, VisitParts visits, HandledReports reports) {}
