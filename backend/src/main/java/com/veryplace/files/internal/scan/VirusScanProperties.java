package com.veryplace.files.internal.scan;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Where ClamAV runs. See "Check Files for Viruses" in docs/SETUP.md. */
@ConfigurationProperties("veryplace.virus-scan")
record VirusScanProperties(
        @DefaultValue("") String host, @DefaultValue("3310") int port) {

    boolean isOn() {
        return !host.isBlank();
    }
}
