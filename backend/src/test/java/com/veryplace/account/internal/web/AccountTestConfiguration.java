package com.veryplace.account.internal.web;

import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;

/** Replaces the outside services, because the tests must not call the real ones. */
@TestConfiguration(proxyBeanMethods = false)
class AccountTestConfiguration {

    static final String LEAKED_PASSWORD = "123456";

    @Bean
    @Primary
    CompromisedPasswordChecker fakeLeakedPasswordChecker() {
        return password -> new CompromisedPasswordDecision(LEAKED_PASSWORD.equals(password));
    }

    @Bean
    @Primary
    FakeEmailSender fakeEmailSender() {
        return new FakeEmailSender();
    }

    /** Keeps the emails in memory. */
    static class FakeEmailSender implements EmailSender {

        static final String BROKEN_ADDRESS = "broken-";

        private final List<EmailMessage> emails = new CopyOnWriteArrayList<>();

        @Override
        public void send(EmailMessage message) {
            emails.add(message);

            if (message.to().startsWith(BROKEN_ADDRESS)) {
                throw new EmailException("Expected by the test");
            }
        }

        List<EmailMessage> sentTo(String address) {
            return emails.stream().filter(email -> email.to().equals(address)).toList();
        }
    }
}
