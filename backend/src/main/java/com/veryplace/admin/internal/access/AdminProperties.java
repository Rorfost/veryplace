package com.veryplace.admin.internal.access;

import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Who the admin is. Only these private settings decide it, so nobody can get the role inside the app. See "Become the
 * Admin" in docs/SETUP.md.
 *
 * @param email the confirmed email address of the account
 * @param codeKey the key that the authenticator app of the admin also has
 */
@ConfigurationProperties("veryplace.admin")
record AdminProperties(
        @DefaultValue("") String email, @DefaultValue("") String codeKey) {

    AdminProperties {
        email = email.strip();
        // Some apps show the key in small letters and in groups of four.
        codeKey = codeKey.replaceAll("\\s", "").toUpperCase(Locale.ROOT);

        if (!codeKey.isEmpty() && !codeKey.matches("[A-Z2-7]{32,}")) {
            throw new IllegalArgumentException(
                    "ADMIN_CODE_KEY must have at least 32 characters, only A to Z and 2 to 7. \"make admin-key\" makes one");
        }
    }

    /** Never with the email alone. The password would be the only lock then. */
    boolean isOn() {
        return !email.isEmpty() && !codeKey.isEmpty();
    }

    boolean isHalfSet() {
        return email.isEmpty() != codeKey.isEmpty();
    }

    /** Leaves both out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "AdminProperties[isOn=%s]".formatted(isOn());
    }
}
