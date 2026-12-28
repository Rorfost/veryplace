package com.veryplace.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Where users write to when they cannot log in, for example after a block. Everybody can see this address.
 *
 * @param email empty until we have one. Then the texts do not mention it
 */
@ConfigurationProperties("veryplace.support")
public record SupportProperties(@DefaultValue("") String email) {

    public boolean hasEmail() {
        return !email.isBlank();
    }
}
