package com.veryplace.sharing.internal.links;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The key from Google. See "Check Links with Google Web Risk" in docs/SETUP.md.
 *
 * @param address only tests change it
 */
@ConfigurationProperties("veryplace.web-risk")
record WebRiskProperties(
        @DefaultValue("") String apiKey,

        @DefaultValue("https://webrisk.googleapis.com/v1/uris:search")
        String address) {

    boolean isOn() {
        return !apiKey.isBlank();
    }

    /** Leaves the key out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "WebRiskProperties[isOn=%s]".formatted(isOn());
    }
}
