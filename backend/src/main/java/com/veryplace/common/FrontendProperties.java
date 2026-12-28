package com.veryplace.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Where users open the website. Use it for links in emails.
 *
 * @param address without a slash at the end, such as {@code https://example.com}
 */
@ConfigurationProperties("veryplace.frontend")
public record FrontendProperties(
        @DefaultValue("http://localhost:3000") String address) {

    public FrontendProperties {
        if (!address.matches("https?://[^\\s/?#]+")) {
            throw new IllegalArgumentException(
                    "FRONTEND_ADDRESS must look like https://example.com, without a slash at the end");
        }
    }

    /** @param path starts with a slash, such as {@code /login} */
    public String addressOf(String path) {
        return address + path;
    }
}
