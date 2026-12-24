package com.veryplace.common.internal.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/** The security rules for every request. The session cookie is set up in {@code application.yaml}. */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    /** Anyone can open these without a login. Every other address stays locked, also when we forget to add it here. */
    private static final String[] PUBLIC_ADDRESSES = {"/actuator/health/**", "/api/v1/csrf-token"};

    /** Public only for POST, such as signing up. The other methods of these addresses stay locked. */
    private static final String[] PUBLIC_POST_ADDRESSES = {
        "/api/v1/accounts", "/api/v1/email-verifications", "/api/v1/email-verifications/confirm"
    };

    /** The API sends only data, so a browser must not load or run anything from an answer. */
    private static final String CONTENT_POLICY = "default-src 'none'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.authorizeHttpRequests(requests -> {
            // Lets the server show an error. The request itself was already checked.
            requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();

            requests.requestMatchers(PUBLIC_ADDRESSES).permitAll();
            requests.requestMatchers(HttpMethod.POST, PUBLIC_POST_ADDRESSES).permitAll();
            requests.anyRequest().authenticated();
        });

        http.csrf(csrf -> csrf.spa().csrfTokenRepository(csrfTokenRepository()));
        http.headers(headers -> headers.contentSecurityPolicy(policy -> policy.policyDirectives(CONTENT_POLICY)));
        http.exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized()));

        // Not needed: our frontend has its own login page, and it decides which page to open after login.
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);

        return http.build();
    }

    // Our frontend must read this cookie to send the token back in the X-XSRF-TOKEN header.
    private static CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.secure(true).sameSite("Lax"));

        return repository;
    }

    // ApiErrorController writes the answer.
    private static AuthenticationEntryPoint unauthorized() {
        return (request, response, exception) -> response.sendError(HttpStatus.UNAUTHORIZED.value());
    }
}
