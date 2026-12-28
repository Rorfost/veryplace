package com.veryplace.health.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param version the commit that runs. Empty on a computer of a developer
 * @param longestWait a service that needs longer for its answer counts as down
 */
@ConfigurationProperties("veryplace.health")
record HealthProperties(
        @DefaultValue("") String version,
        @DefaultValue("5s") Duration longestWait) {}
