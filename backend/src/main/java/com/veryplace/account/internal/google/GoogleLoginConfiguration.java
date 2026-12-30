package com.veryplace.account.internal.google;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.SessionManagementConfigurer.SessionFixationConfigurer;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.web.client.RestClient;

/**
 * Login with Google, for two addresses only. Spring Security talks to Google and checks every answer. We only decide
 * which account the user gets.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GoogleLoginProperties.class)
class GoogleLoginConfiguration {

    /** Spring adds the name of the service, so the login starts at {@code /api/v1/auth/google}. */
    private static final String BASE = "/api/v1/auth";

    private static final String GOOGLE = "google";

    static final String START = BASE + "/" + GOOGLE;

    /** Google sends the user back here. It must be the same in the Google Cloud Console. */
    static final String CALLBACK = START + "/callback";

    // Runs before the general rules in SecurityConfiguration, which refuse both addresses.
    @Bean
    @Order(1)
    SecurityFilterChain googleLoginFilterChain(
            HttpSecurity http,
            GoogleLoginProperties properties,
            FrontendProperties frontend,
            GoogleLoginService accounts,
            LoginSessions sessions,
            GooglePhotos photos,
            RateLimiter rateLimiter) {

        http.securityMatchers(requests -> requests.requestMatchers(HttpMethod.GET, START, CALLBACK));

        GoogleLoginPages pages = new GoogleLoginPages(frontend);
        http.addFilterBefore(
                new GoogleLoginGuard(properties, rateLimiter, pages), OAuth2AuthorizationRequestRedirectFilter.class);

        if (properties.isOn()) {
            logInWithGoogle(
                    http, clientFor(properties, frontend), new GoogleLoginResult(accounts, sessions, photos, pages));
        }

        // LoginSessions saves the login. Spring must not save the Google user too.
        http.securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()));

        // LoginSessions also starts a new session. If Spring changes the ID just before that, the old session stays.
        http.sessionManagement(session -> session.sessionFixation(SessionFixationConfigurer::none));

        // Protects only changes, and these addresses accept only GET. The "state" from Google does the same job here.
        http.csrf(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);
        http.logout(AbstractHttpConfigurer::disable);

        return http.build();
    }

    private static void logInWithGoogle(HttpSecurity http, ClientRegistration client, GoogleLoginResult result) {
        ClientRegistrationRepository clients = new InMemoryClientRegistrationRepository(client);

        http.oauth2Login(login -> login.clientRegistrationRepository(clients)
                .authorizedClientRepository(new ForgetGoogleTokens())
                .authorizationEndpoint(start -> start.authorizationRequestResolver(requestsFor(clients))
                        .authorizationRequestRepository(new GoogleLoginAttempts()))
                .redirectionEndpoint(callback -> callback.baseUri(CALLBACK))
                .tokenEndpoint(token -> token.accessTokenResponseClient(tokenClient()))
                .successHandler(result)
                .failureHandler(result));
    }

    private static ClientRegistration clientFor(GoogleLoginProperties properties, FrontendProperties frontend) {
        return CommonOAuth2Provider.GOOGLE
                .getBuilder(GOOGLE)
                .clientId(properties.clientId())
                .clientSecret(properties.clientSecret())
                .authorizationUri(properties.loginAddress())
                .tokenUri(properties.tokenAddress())
                .jwkSetUri(properties.keysAddress())
                // The browser reaches us only through the frontend.
                .redirectUri(frontend.addressOf(CALLBACK))
                // The first answer already holds the name and the email, so do not ask a second time.
                .userInfoUri(null)
                .build();
    }

    private static OAuth2AuthorizationRequestResolver requestsFor(ClientRegistrationRepository clients) {
        DefaultOAuth2AuthorizationRequestResolver requests =
                new DefaultOAuth2AuthorizationRequestResolver(clients, BASE);

        // Always let the user choose. Otherwise Google may take the wrong account without asking.
        requests.setAuthorizationRequestCustomizer(
                request -> request.additionalParameters(parameters -> parameters.put("prompt", "select_account")));

        return requests;
    }

    /** The same as Spring's own client, but it does not wait forever when Google does not answer. */
    private static OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> tokenClient() {
        OAuth2ErrorResponseErrorHandler errors = new OAuth2ErrorResponseErrorHandler();

        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(10));

        RestClientAuthorizationCodeTokenResponseClient client = new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(RestClient.builder()
                .requestFactory(requests)
                .configureMessageConverters(converters -> converters
                        .addCustomConverter(new FormHttpMessageConverter())
                        .addCustomConverter(new OAuth2AccessTokenResponseHttpMessageConverter()))
                .defaultStatusHandler(
                        HttpStatusCode::isError,
                        (request, response) -> errors.handleError(request.getURI(), request.getMethod(), response))
                .build());

        return client;
    }
}
