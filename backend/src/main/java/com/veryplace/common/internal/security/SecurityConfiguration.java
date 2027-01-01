package com.veryplace.common.internal.security;

import com.veryplace.common.AdminAccess;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy;
import org.springframework.session.config.SessionRepositoryCustomizer;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.session.jdbc.PostgreSqlJdbcIndexedSessionRepositoryCustomizer;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** The security rules for every request. See {@link SessionCookie} for the login cookie. */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    /** Anyone can open these without a login. Every other address stays locked, also when we forget to add it here. */
    private static final String[] PUBLIC_ADDRESSES = {"/actuator/health/**", "/api/v1/csrf-token"};

    /**
     * The only change without a CSRF token. It counts one visit of nobody in particular, so another website could do no
     * harm with it. And a new visitor does not need an extra request for the token.
     */
    private static final String VISITS = "/api/v1/visits";

    /** Public only for GET. Visitors look at what other people shared. */
    static final String[] PUBLIC_GET_ADDRESSES = {
        "/api/v1/shared-items/{code}",
        "/api/v1/shared-items/{username}/{name}",
        "/api/v1/shared-files/{downloadKey}",
        "/api/v1/shared-pictures/{pictureKey}/notes/{noteId}/pictures/{pictureId}",
        "/api/v1/shared-pictures/{pictureKey}/files/{fileId}",
        "/api/v1/shared-pictures/{pictureKey}/cover",
        "/api/v1/shared-pictures/{pictureKey}/qr-code",
        "/api/v1/shared-covers/{pictureId}",
        "/api/v1/shared-collection",
        "/api/v1/shared-collection/notes/{noteId}",
        "/api/v1/shared-collection/votes",
        "/api/v1/shared-collection/work",
        "/api/v1/shared-collection/community",
        "/api/v1/collecting",
        "/api/v1/profiles/{username}",
        "/api/v1/profiles/{username}/photos/{photoId}",
        "/api/v1/profiles/{username}/community",
        "/api/v1/public-collections",
        "/api/v1/guest-sharing",
        "/api/v1/announcement",
        "/api/v1/status",
        "/api/v1/health",
        "/api/v1/health/services"
    };

    /**
     * Public only for POST, such as signing up. The other methods of these addresses stay locked.
     *
     * <p>Name every address. With "/api/v1/auth/**", a new address could become public by accident.
     */
    static final String[] PUBLIC_POST_ADDRESSES = {
        "/api/v1/auth/signup",
        "/api/v1/auth/verify-email",
        "/api/v1/auth/resend-verification",
        "/api/v1/auth/login",
        // A user whose login already ended can still press "Log out".
        "/api/v1/auth/logout",
        "/api/v1/auth/forgot-password",
        "/api/v1/auth/reset-password",
        "/api/v1/auth/undo-email-change",
        "/api/v1/auth/restore-account",
        "/api/v1/shared-items/{code}/opens",
        "/api/v1/shared-items/{username}/{name}/opens",
        "/api/v1/shared-collection/files/{fileId}/downloads",
        "/api/v1/collecting/things",
        "/api/v1/collecting/files",
        "/api/v1/stopped-follows",
        "/api/v1/guest-links",
        "/api/v1/guest-texts",
        "/api/v1/content-reports",
        VISITS
    };

    /** Public only for DELETE. A guest proves with a secret key that the item belongs to them. */
    static final String[] PUBLIC_DELETE_ADDRESSES = {
        "/api/v1/guest-items/{itemId}", "/api/v1/collecting/things/{sentThingId}"
    };

    /** The API sends only data, so a browser must not load or run anything from an answer. */
    private static final String CONTENT_POLICY = "default-src 'none'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CsrfTokenRepository csrfTokens,
            AdminAccess admins,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errorAnswers) {

        http.authorizeHttpRequests(requests -> {
            // Lets the server show an error. The request itself was already checked.
            requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();

            requests.requestMatchers(PUBLIC_ADDRESSES).permitAll();
            requests.requestMatchers(HttpMethod.GET, PUBLIC_GET_ADDRESSES).permitAll();
            requests.requestMatchers(HttpMethod.POST, PUBLIC_POST_ADDRESSES).permitAll();
            requests.requestMatchers(HttpMethod.DELETE, PUBLIC_DELETE_ADDRESSES).permitAll();
            requests.anyRequest().authenticated();
        });
        http.addFilterAfter(new AdminAreaFilter(admins, errorAnswers), AuthorizationFilter.class);

        http.csrf(csrf -> csrf.csrfTokenRepository(csrfTokens)
                .csrfTokenRequestHandler(new CsrfHeader())
                .ignoringRequestMatchers(VISITS));
        http.securityContext(context -> context.securityContextRepository(new AccountIdSecurityContextRepository()));
        http.headers(headers -> {
            headers.contentSecurityPolicy(policy -> policy.policyDirectives(CONTENT_POLICY));
            // No other website can show a file or a QR code from here as if it were its own.
            headers.crossOriginResourcePolicy(policy -> policy.policy(CrossOriginResourcePolicy.SAME_ORIGIN));
        });
        http.exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized()));

        // Not needed: our frontend has its own login page, and it decides which page to open after login.
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);

        return http.build();
    }

    /**
     * For the passwords of accounts and of shared items. Hashes with bcrypt, and saves the name of the method with each
     * hash, so we can change the method later.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    CookieSerializer sessionCookie() {
        return new SessionCookie();
    }

    /**
     * The library reads one login after the other, but its own query does not sort them. In a large table, the names of
     * the browsers could get lost.
     */
    @Bean
    SessionRepositoryCustomizer<JdbcIndexedSessionRepository> sortedSessions() {
        return sessions -> sessions.setListSessionsByPrincipalNameQuery("""
                SELECT s.primary_id, s.session_id, s.creation_time, s.last_access_time, s.max_inactive_interval,
                    a.attribute_name, a.attribute_bytes
                FROM spring_session s
                LEFT JOIN spring_session_attributes a ON a.session_primary_id = s.primary_id
                WHERE s.principal_name = ?
                ORDER BY s.primary_id
                """);
    }

    /** A page sends many requests at the same time. Without this, two that save the same into the login fail. */
    @Bean
    PostgreSqlJdbcIndexedSessionRepositoryCustomizer sessionsForManyRequests() {
        return new PostgreSqlJdbcIndexedSessionRepositoryCustomizer();
    }

    /** Our frontend must read this cookie to send the token back in the X-XSRF-TOKEN header. */
    @Bean
    CsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie.secure(true).sameSite("Lax"));

        return repository;
    }

    // ApiErrorController writes the answer.
    private static AuthenticationEntryPoint unauthorized() {
        return (request, response, exception) -> response.sendError(HttpStatus.UNAUTHORIZED.value());
    }
}
