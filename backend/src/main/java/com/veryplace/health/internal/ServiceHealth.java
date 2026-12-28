package com.veryplace.health.internal;

import io.swagger.v3.oas.annotations.media.Schema;

record ServiceHealth(
        ServiceName name,
        Status status,

        @Schema(description = "How long the answer took. Empty when the service is off", nullable = true)
        Long milliseconds) {

    enum ServiceName {
        DATABASE,
        FILE_STORAGE
    }

    enum Status {
        UP,
        DOWN,
        /** Not connected on purpose, such as the storage on a computer of a developer. */
        OFF
    }
}
