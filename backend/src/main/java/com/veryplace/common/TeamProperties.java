package com.veryplace.common;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Who gets the emails that are only for us, such as a warning or a new report.
 *
 * @param email empty when nobody should get them
 */
@ConfigurationProperties("veryplace.team")
public record TeamProperties(@DefaultValue("") String email) {

    public boolean hasEmail() {
        return !email.isBlank();
    }
}
