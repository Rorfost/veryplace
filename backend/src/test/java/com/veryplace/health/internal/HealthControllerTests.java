package com.veryplace.health.internal;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.health.internal.ServiceHealth.ServiceName;
import com.veryplace.health.internal.ServiceHealth.Status;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

/** Nobody is logged in here, because the login itself needs the database. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "veryplace.health.version=0123456789abcdef")
@AutoConfigureMockMvc
class HealthControllerTests {

    @Autowired
    MockMvc mvc;

    @MockitoSpyBean
    ServiceChecks checks;

    @Test
    void showsHowTheServerIsDoing() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.version").value("0123456"))
                .andExpect(jsonPath("$.startedAt").exists())
                .andExpect(jsonPath("$.runningSeconds").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.usedMemoryBytes").value(greaterThan(0)))
                .andExpect(jsonPath("$.maxMemoryBytes").value(greaterThan(0)))
                .andExpect(jsonPath("$").value(hasKey("cpuPercent")));
    }

    @Test
    void asksTheRealDatabase() throws Exception {
        mvc.perform(get("/api/v1/health/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.checkedAt").exists())
                .andExpect(jsonPath("$.services[*].name").value(contains("DATABASE", "FILE_STORAGE")))
                .andExpect(jsonPath("$.services[*].status").value(contains("UP", "OFF")))
                .andExpect(jsonPath("$.services[0].milliseconds").value(greaterThanOrEqualTo(0)));
    }

    // A watching service looks only at the status of the answer.
    @Test
    void aServiceThatIsDownIsAnErrorWithoutDetails() throws Exception {
        var down = new ServiceHealth(ServiceName.DATABASE, Status.DOWN, 5000L);
        when(checks.checkAll()).thenReturn(new ServicesHealthResponse(Status.DOWN, Instant.now(), List.of(down)));

        mvc.perform(get("/api/v1/health/services"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.services[0]").value(not(hasKey("error"))));
    }
}
