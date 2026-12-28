package com.veryplace.common.internal.ratelimit;

import com.zaxxer.hikari.HikariDataSource;
import io.github.bucket4j.TimeMeter;
import jakarta.annotation.PreDestroy;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class RateLimitConfiguration {

    /** Enough, because it takes only a few milliseconds to count a try. */
    private static final int CONNECTIONS = 2;

    /**
     * Own connections, only for the limits. Some services count a try while they already hold a connection of the app.
     * When it needed a second one from the same place, a few people at the same moment would wait for each other.
     */
    private final HikariDataSource connections = new HikariDataSource();

    @Bean
    DefaultRateLimiter rateLimiter(DataSource database) throws SQLException {
        database.unwrap(HikariDataSource.class).copyStateTo(connections);
        connections.setPoolName("rate-limits");
        connections.setMaximumPoolSize(CONNECTIONS);

        return new DefaultRateLimiter(connections, TimeMeter.SYSTEM_MILLISECONDS);
    }

    @PreDestroy
    void close() {
        connections.close();
    }
}
