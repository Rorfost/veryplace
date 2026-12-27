package com.veryplace.admin.internal.numbers;

import java.util.List;

/** @param days one entry for each day, the oldest first. The last one is today, so it still grows */
record DailyNumbersResponse(List<DayNumbersResponse> days) {}
