package com.veryplace.visits.internal;

import com.veryplace.visits.VisitArea;
import com.veryplace.visits.VisitDevice;
import com.veryplace.visits.VisitSource;
import jakarta.validation.constraints.NotNull;

record CountVisitRequest(
        @NotNull VisitArea area,
        @NotNull VisitDevice device,
        @NotNull VisitSource source) {}
