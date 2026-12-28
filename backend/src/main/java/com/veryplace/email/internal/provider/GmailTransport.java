package com.veryplace.email.internal.provider;

import com.veryplace.email.EmailException;
import com.veryplace.email.internal.service.EmailProperties;
import com.veryplace.email.internal.service.EmailTransport;
import com.veryplace.email.internal.service.TemporaryEmailException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Sends real emails from our Gmail account. It uses HTTPS, which hosts do not block. */
class GmailTransport implements EmailTransport {

    private final RestClient google =
            RestClient.builder().requestFactory(requests()).build();

    private final GoogleAccessToken accessToken;
    private final String sendAddress;

    GmailTransport(EmailProperties.Gmail settings, String tokenAddress, String sendAddress) {
        this.accessToken = new GoogleAccessToken(google, settings, tokenAddress);
        this.sendAddress = sendAddress;
    }

    @Override
    public void send(MimeMessage email) {
        String token = accessToken.get();

        try {
            google.post()
                    .uri(sendAddress)
                    .headers(headers -> headers.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("raw", encode(email)))
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException exception) {
            throw new TemporaryEmailException("Gmail did not answer");
        } catch (RestClientResponseException exception) {
            throw problemFor(exception);
        }
    }

    // Google's own message can hold the address, so pass on only the status.
    private EmailException problemFor(RestClientResponseException exception) {
        HttpStatusCode status = exception.getStatusCode();
        String message = "Gmail did not send the email, status " + status.value();

        if (status.isSameCodeAs(HttpStatus.UNAUTHORIZED)) {
            accessToken.forget();
            return new TemporaryEmailException(message);
        }

        // Gmail also uses 403 for "too many emails in a short time".
        boolean tooMany = status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS)
                || exception.getResponseBodyAsString().contains("ateLimitExceeded");

        return tooMany || status.is5xxServerError()
                ? new TemporaryEmailException(message)
                : new EmailException(message);
    }

    private static String encode(MimeMessage email) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try {
            email.writeTo(bytes);
        } catch (IOException | MessagingException exception) {
            throw new EmailException(
                    "The email could not be read: " + exception.getClass().getSimpleName());
        }

        return Base64.getUrlEncoder().encodeToString(bytes.toByteArray());
    }

    private static SimpleClientHttpRequestFactory requests() {
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(5));
        requests.setReadTimeout(Duration.ofSeconds(10));

        return requests;
    }
}
