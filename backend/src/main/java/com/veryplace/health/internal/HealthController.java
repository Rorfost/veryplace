package com.veryplace.health.internal;

import com.sun.management.OperatingSystemMXBean;
import com.veryplace.health.internal.ServiceHealth.Status;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shows where a problem is: in our server, or in a service that it needs.
 *
 * <p>Everybody can open both addresses, because nobody can log in while the database is away. So they never show a
 * secret, an address or an error text.
 */
@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
class HealthController {

    private static final int SHORT_VERSION = 7;

    private final HealthProperties settings;
    private final ServiceChecks checks;

    @Operation(
            summary = "See how the server is doing",
            description = "Asks no other service, so it also answers while the database is away.")
    @GetMapping
    ServerHealthResponse findServerHealth() {
        Instant startedAt =
                Instant.ofEpochMilli(ManagementFactory.getRuntimeMXBean().getStartTime());
        Runtime java = Runtime.getRuntime();

        return new ServerHealthResponse(
                Status.UP,
                shortVersion(),
                startedAt,
                Duration.between(startedAt, Instant.now()).toSeconds(),
                java.totalMemory() - java.freeMemory(),
                java.maxMemory(),
                cpuPercent());
    }

    private String shortVersion() {
        String version = settings.version();

        return version.isEmpty() ? null : version.substring(0, Math.min(SHORT_VERSION, version.length()));
    }

    private static Integer cpuPercent() {
        double load =
                ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class).getProcessCpuLoad();

        // Java answers with a negative number until it knows the load.
        return load < 0 ? null : (int) Math.round(load * 100);
    }

    @Operation(
            summary = "See if the database and the file storage work",
            description = "Asks both a small question. The answer can be up to 30 seconds old.")
    @ApiResponse(responseCode = "200", description = "Everything that is connected works")
    @ApiResponse(responseCode = "503", description = "At least one of them is down")
    @GetMapping("/services")
    ResponseEntity<ServicesHealthResponse> findServicesHealth() {
        ServicesHealthResponse health = checks.checkAll();
        HttpStatus status = health.status() == Status.DOWN ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK;

        return ResponseEntity.status(status).body(health);
    }
}
