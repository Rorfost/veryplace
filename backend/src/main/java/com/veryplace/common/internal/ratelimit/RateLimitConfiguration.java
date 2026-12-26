package com.veryplace.common.internal.ratelimit;

import io.github.bucket4j.TimeMeter;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class RateLimitConfiguration {

    @Bean
    DefaultRateLimiter rateLimiter(DataSource database) {
        return new DefaultRateLimiter(database, TimeMeter.SYSTEM_MILLISECONDS);
    }
}
