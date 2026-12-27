package com.veryplace.admin.internal.reports;

import jakarta.validation.constraints.NotNull;

/** @param inProgress false makes the case new again */
record UpdateReportCaseRequest(@NotNull Boolean inProgress) {}
