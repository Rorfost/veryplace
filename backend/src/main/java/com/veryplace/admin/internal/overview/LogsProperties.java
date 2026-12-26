package com.veryplace.admin.internal.overview;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The logs stay at the host or at a log service. The admin area only has a link to them.
 *
 * @param logsAddress empty when there is no such page
 */
@ConfigurationProperties("veryplace.admin")
record LogsProperties(@DefaultValue("") String logsAddress) {

    LogsProperties {
        // The admin clicks on it, so it must never be something like "javascript:".
        if (!logsAddress.isEmpty() && !logsAddress.matches("https?://\\S+")) {
            throw new IllegalArgumentException("ADMIN_LOGS_ADDRESS must look like https://example.com/logs");
        }
    }
}
