package com.veryplace;

import com.veryplace.common.ClientAddress;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Two small addresses that say what the server knows about a request. */
@TestConfiguration(proxyBeanMethods = false)
@Import(TestPages.Answers.class)
class TestPages {

    // Opens only this one without a login. Every other address uses the real rules.
    @Bean
    @Order(0)
    SecurityFilterChain addressOfTheVisitor(HttpSecurity http) {
        return http.securityMatcher("/test/address")
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    @RestController
    static class Answers {

        @GetMapping("/test/who-am-i")
        UUID whoAmI(@AuthenticationPrincipal UUID accountId) {
            return accountId;
        }

        @GetMapping("/test/address")
        String address(HttpServletRequest request) {
            return ClientAddress.of(request);
        }
    }
}
