package com.veryplace.account.internal.google;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The keys from Google. See "Log In with Google" in docs/SETUP.md.
 *
 * @param loginAddress the page where the user chooses a Google account. Only tests change the addresses
 * @param tokenAddress tells us who the user is
 * @param keysAddress the public keys that prove that an answer is from Google
 * @param photoAddresses which addresses can have the photo of a user, as a regular expression. We open no others
 */
@ConfigurationProperties("veryplace.google-login")
record GoogleLoginProperties(
        @DefaultValue("") String clientId,
        @DefaultValue("") String clientSecret,

        @DefaultValue("https://accounts.google.com/o/oauth2/v2/auth")
        String loginAddress,

        @DefaultValue("https://oauth2.googleapis.com/token") String tokenAddress,

        @DefaultValue("https://www.googleapis.com/oauth2/v3/certs")
        String keysAddress,

        @DefaultValue("https://lh\\d\\.googleusercontent\\.com/.+")
        String photoAddresses) {

    GoogleLoginProperties {
        if (clientId.isBlank() != clientSecret.isBlank()) {
            throw new IllegalArgumentException("Google login needs both GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET");
        }
    }

    boolean isOn() {
        return !clientId.isBlank();
    }

    /** Leaves the secret out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "GoogleLoginProperties[isOn=%s]".formatted(isOn());
    }
}
