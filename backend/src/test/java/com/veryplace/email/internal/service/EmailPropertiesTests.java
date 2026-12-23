package com.veryplace.email.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class EmailPropertiesTests {

    private final ApplicationContextRunner app = new ApplicationContextRunner().withUserConfiguration(Settings.class);

    @Test
    void usesTheTestInboxByDefault() {
        app.run(context ->
                assertThat(context.getBean(EmailProperties.class).provider()).isEqualTo(EmailProperties.Provider.SMTP));
    }

    @Test
    void stopsTheAppWhenAGmailSettingIsMissing() {
        app.withPropertyValues(
                        "veryplace.email.provider=gmail",
                        "veryplace.email.from=veryplace@example.com",
                        "veryplace.email.gmail.client-id=my-id")
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining("GMAIL_CLIENT_SECRET")
                        .hasMessageContaining("GMAIL_REFRESH_TOKEN")
                        .hasMessageNotContaining("GMAIL_CLIENT_ID"));
    }

    @Test
    void startsWithAllGmailSettingsAndHidesTheSecrets() {
        app.withPropertyValues(
                        "veryplace.email.provider=gmail",
                        "veryplace.email.from=veryplace@example.com",
                        "veryplace.email.gmail.client-id=my-id",
                        "veryplace.email.gmail.client-secret=my-secret",
                        "veryplace.email.gmail.refresh-token=my-refresh-token")
                .run(context -> assertThat(
                                context.getBean(EmailProperties.class).toString())
                        .contains("GMAIL")
                        .doesNotContain("my-secret", "my-refresh-token"));
    }

    @EnableConfigurationProperties(EmailProperties.class)
    static class Settings {}
}
