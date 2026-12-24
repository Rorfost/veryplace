package com.veryplace.common.internal.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.common.ClientAddress;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The setting for the real site, where every request comes through a proxy. A proxy adds the address it sees at the end
 * of the list, so everything before it can be a lie. Uses a real server, because it reads this header.
 */
@Import({
    TestcontainersConfiguration.class,
    ForwardedAddressTests.TestController.class,
    ForwardedAddressTests.TestSecurityConfiguration.class
})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "FORWARD_HEADERS_STRATEGY=native")
class ForwardedAddressTests {

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "203.0.113.5 | 203.0.113.5",
                "2001:db8:1:2::1 | 2001:db8:1:2:0:0:0:0/64",
                // The user made up the first address. Our proxy added the second.
                "198.51.100.9, 203.0.113.5 | 203.0.113.5",
                "10.0.0.1, 203.0.113.5 | 203.0.113.5",
                // Two proxies of the host, one after the other.
                "198.51.100.9, 203.0.113.5, 10.0.0.2 | 203.0.113.5"
            })
    void usesTheAddressThatOurProxySaw(String header, String expected) throws Exception {
        assertThat(addressFor("X-Forwarded-For", header)).isEqualTo(expected);
    }

    @Test
    void usesTheConnectionWhenTheHeaderIsMissing() throws Exception {
        assertThat(addressFor("X-Other", "203.0.113.5")).isEqualTo("127.0.0.1");
    }

    @ParameterizedTest
    @CsvSource({"X-Real-IP, 203.0.113.5", "Forwarded, for=203.0.113.5", "X-Client-IP, 203.0.113.5"})
    void ignoresOtherHeadersThatNameAnAddress(String name, String value) throws Exception {
        assertThat(addressFor(name, value)).isEqualTo("127.0.0.1");
    }

    private String addressFor(String headerName, String headerValue) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/test/address"))
                .header(headerName, headerValue)
                .build();

        return client.send(request, BodyHandlers.ofString()).body();
    }

    @RestController
    static class TestController {

        @GetMapping("/test/address")
        String address(HttpServletRequest request) {
            return ClientAddress.of(request);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestSecurityConfiguration {

        // Opens only the address of this test. Every other address uses the real rules.
        @Bean
        @Order(0)
        SecurityFilterChain testAddress(HttpSecurity http) {
            return http.securityMatcher("/test/address")
                    .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                    .build();
        }
    }
}
