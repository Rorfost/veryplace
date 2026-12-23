package com.veryplace.account.internal.service;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.password.HaveIBeenPwnedRestApiPasswordChecker;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
class PasswordConfiguration {

    private static final String LEAKED_PASSWORDS_ADDRESS = "https://api.pwnedpasswords.com/range/";
    private static final Duration LONGEST_WAIT = Duration.ofSeconds(2);

    /** Hashes with bcrypt. Saves the name of the method with each hash, so we can change the method later. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    CompromisedPasswordChecker leakedPasswordChecker() {
        return leakedPasswordChecker(LEAKED_PASSWORDS_ADDRESS);
    }

    /**
     * Asks the service Have I Been Pwned. It gets only the first 5 characters of the password's hash.
     *
     * <p>When the service fails or is too slow, the password is accepted, so people can still sign up.
     */
    static CompromisedPasswordChecker leakedPasswordChecker(String address) {
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(LONGEST_WAIT);
        requests.setReadTimeout(LONGEST_WAIT);

        HaveIBeenPwnedRestApiPasswordChecker checker = new HaveIBeenPwnedRestApiPasswordChecker();
        checker.setRestClient(
                RestClient.builder().baseUrl(address).requestFactory(requests).build());

        return checker;
    }
}
