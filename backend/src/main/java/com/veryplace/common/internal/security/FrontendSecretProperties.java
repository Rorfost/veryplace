package com.veryplace.common.internal.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Only our website and the backend know this secret. See "The Secret Between Website and Backend" in docs/OPERATIONS.md.
 *
 * @param secret empty when nobody else can reach the backend, such as on your own computer
 */
@ConfigurationProperties("veryplace.frontend")
record FrontendSecretProperties(@DefaultValue("") String secret) {

    FrontendSecretProperties {
        secret = secret.strip();

        // Only signs that every header can hold.
        if (!secret.isEmpty() && !secret.matches("[\\x21-\\x7E]{32,}")) {
            throw new IllegalArgumentException(
                    "FRONTEND_SECRET must have at least 32 letters or numbers, without spaces");
        }
    }

    boolean isOn() {
        return !secret.isEmpty();
    }

    /** Always takes the same time, so nobody can find the secret letter by letter. */
    boolean isRight(String answer) {
        return answer != null
                && MessageDigest.isEqual(
                        secret.getBytes(StandardCharsets.UTF_8), answer.getBytes(StandardCharsets.UTF_8));
    }

    /** Leaves the secret out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "FrontendSecretProperties[isOn=%s]".formatted(isOn());
    }
}
