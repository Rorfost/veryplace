package com.veryplace.common.internal.ratelimit;

import io.github.bucket4j.TimeMeter;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class RateLimitConfiguration {

    @Bean
    DefaultRateLimiter rateLimiter(DataSource database) {
        return new DefaultRateLimiter(database, TimeMeter.SYSTEM_MILLISECONDS);
    }
}
