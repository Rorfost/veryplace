package com.veryplace.email.internal.provider;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.veryplace.email.EmailException;
import com.veryplace.email.internal.service.EmailProperties;
import com.veryplace.email.internal.service.TemporaryEmailException;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * The short-lived key for Gmail. Google gives a new one, usually for one hour, in exchange for our long-lived refresh
 * token.
 */
@RequiredArgsConstructor
class GoogleAccessToken {

    // Ask for a new token a little early, so it cannot expire on the way to Google.
    private static final Duration SAFETY_TIME = Duration.ofMinutes(1);

    private final RestClient google;
    private final EmailProperties.Gmail settings;
    private final String tokenAddress;

    private String token;
    private Instant useUntil = Instant.MIN;

    synchronized String get() {
        if (token == null || Instant.now().isAfter(useUntil)) {
            TokenResponse response = requestToken();

            token = response.accessToken();
            useUntil = Instant.now().plusSeconds(response.expiresIn()).minus(SAFETY_TIME);
        }

        return token;
    }

    synchronized void forget() {
        token = null;
    }

    private TokenResponse requestToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("client_id", settings.clientId());
        form.add("client_secret", settings.clientSecret());
        form.add("refresh_token", settings.refreshToken());

        try {
            return google.post()
                    .uri(tokenAddress)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (ResourceAccessException exception) {
            throw new TemporaryEmailException("Google did not answer");
        } catch (RestClientResponseException exception) {
            throw problemFor(exception.getStatusCode());
        }
    }

    private static EmailException problemFor(HttpStatusCode status) {
        if (status.is5xxServerError() || status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS)) {
            return new TemporaryEmailException("Google gave no access token, status " + status.value());
        }

        return new EmailException("Google does not accept our Gmail settings, status " + status.value()
                + ". Create a new refresh token, see docs/SETUP.md");
    }

    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn) {}
}
