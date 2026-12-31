package com.veryplace.account;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.veryplace.email.EmailException;
import com.veryplace.email.EmailMessage;
import com.veryplace.email.EmailSender;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Replaces the outside services, because the tests must not call the real ones. */
@TestConfiguration(proxyBeanMethods = false)
public class AccountTestConfiguration {

    public static final String LEAKED_PASSWORD = "123456";

    @Bean
    @Primary
    CompromisedPasswordChecker fakeLeakedPasswordChecker() {
        return password -> new CompromisedPasswordDecision(LEAKED_PASSWORD.equals(password));
    }

    /** Hashes like the real one, but 64 times faster. Almost every test logs in at least one user. */
    @Bean
    @Primary
    PasswordEncoder fastPasswordEncoder() {
        return new DelegatingPasswordEncoder("bcrypt", Map.of("bcrypt", new BCryptPasswordEncoder(4)));
    }

    /** Each request comes from a new address, so only tests about rate limits reach a limit. */
    @Bean
    MockMvcBuilderCustomizer newAddressForEachRequest() {
        return builder -> builder.defaultRequest(get("/").with(request -> {
            request.setRemoteAddr(newAddress());

            return request;
        }));
    }

    /** For several requests from the same network. */
    public static RequestPostProcessor from(String network) {
        return request -> {
            request.setRemoteAddr(network);

            return request;
        };
    }

    public static String newAddress() {
        var random = ThreadLocalRandom.current();

        return "10.%d.%d.%d".formatted(random.nextInt(256), random.nextInt(256), random.nextInt(256));
    }

    @Bean
    @Primary
    FakeEmailSender fakeEmailSender() {
        return new FakeEmailSender();
    }

    /** Keeps the emails in memory. */
    public static class FakeEmailSender implements EmailSender {

        public static final String BROKEN_ADDRESS = "broken-";

        private final List<EmailMessage> emails = new CopyOnWriteArrayList<>();

        @Override
        public void send(EmailMessage message) {
            emails.add(message);

            if (message.to().startsWith(BROKEN_ADDRESS)) {
                throw new EmailException("Expected by the test");
            }
        }

        public List<EmailMessage> sentTo(String address) {
            return emails.stream().filter(email -> email.to().equals(address)).toList();
        }
    }
}
