package com.veryplace.health.internal;

import com.veryplace.health.internal.ServiceHealth.Status;
import java.time.Instant;
import java.util.List;

/** @param status DOWN when one of the services is down */
record ServicesHealthResponse(Status status, Instant checkedAt, List<ServiceHealth> services) {}
