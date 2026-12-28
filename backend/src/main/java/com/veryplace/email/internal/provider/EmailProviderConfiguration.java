package com.veryplace.email.internal.provider;

import com.veryplace.email.internal.service.EmailProperties;
import com.veryplace.email.internal.service.EmailTransport;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

/** Chooses the email service from the settings. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(EmailProperties.class)
class EmailProviderConfiguration {

    private static final String GOOGLE_TOKEN_ADDRESS = "https://oauth2.googleapis.com/token";
    private static final String GMAIL_SEND_ADDRESS = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

    @Bean
    EmailTransport emailTransport(EmailProperties properties, JavaMailSender mailSender) {
        return switch (properties.provider()) {
            case SMTP -> new SmtpTransport(mailSender);
            case GMAIL -> new GmailTransport(properties.gmail(), GOOGLE_TOKEN_ADDRESS, GMAIL_SEND_ADDRESS);
        };
    }
}
