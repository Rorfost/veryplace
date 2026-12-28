package com.veryplace.export.internal.web;

import java.time.Instant;

/** @param downloadableUntil start the download before this time, on the same device */
record ConfirmedExportResponse(Instant downloadableUntil) {}
