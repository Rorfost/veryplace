package com.veryplace.email.internal.service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param from the address that people see as the sender. Gmail needs the address of the Gmail account here
 * @param retryDelay how long to wait before the second try
 */
@ConfigurationProperties("veryplace.email")
public record EmailProperties(
        @DefaultValue("smtp") Provider provider,
        @DefaultValue("veryplace@example.com") String from,
        @DefaultValue("1s") Duration retryDelay,
        @DefaultValue Gmail gmail) {

    public EmailProperties {
        if (!from.contains("@")) {
            throw new IllegalArgumentException("EMAIL_FROM must be an email address");
        }

        if (provider == Provider.GMAIL && !gmail.missingSettings().isEmpty()) {
            throw new IllegalArgumentException(
                    "Gmail cannot send emails without " + String.join(", ", gmail.missingSettings()));
        }
    }

    public enum Provider {
        /** The test inbox on a developer's computer. */
        SMTP,
        /** Real emails, through the web API of Gmail. */
        GMAIL
    }

    public record Gmail(
            @DefaultValue("") String clientId,
            @DefaultValue("") String clientSecret,
            @DefaultValue("") String refreshToken) {

        private List<String> missingSettings() {
            Map<String, String> settings = new LinkedHashMap<>();
            settings.put("GMAIL_CLIENT_ID", clientId);
            settings.put("GMAIL_CLIENT_SECRET", clientSecret);
            settings.put("GMAIL_REFRESH_TOKEN", refreshToken);

            return settings.entrySet().stream()
                    .filter(setting -> setting.getValue().isBlank())
                    .map(Map.Entry::getKey)
                    .toList();
        }

        /** Leaves the secrets out, so they can never appear in the logs. */
        @Override
        public String toString() {
            return "Gmail[hidden]";
        }
    }
}
