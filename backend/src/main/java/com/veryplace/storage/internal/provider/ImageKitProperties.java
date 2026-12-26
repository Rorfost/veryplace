package com.veryplace.storage.internal.provider;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The keys from ImageKit. See "Store Files with ImageKit" in docs/SETUP.md.
 *
 * @param folder keeps the files of development and of the real site apart in one ImageKit account
 * @param uploadAddress only tests change the last four values
 * @param retryDelay the pause before the second try. The next pause is longer
 * @param longestWait for one answer. After this time, we also do not start another try
 */
@ConfigurationProperties("veryplace.storage.imagekit")
record ImageKitProperties(
        @DefaultValue("") String privateKey,
        @DefaultValue("") String urlEndpoint,
        @DefaultValue("veryplace-development") String folder,

        @DefaultValue("https://upload.imagekit.io/api/v1/files/upload")
        String uploadAddress,

        @DefaultValue("https://api.imagekit.io/v1") String apiAddress,
        @DefaultValue("1s") Duration retryDelay,
        @DefaultValue("60s") Duration longestWait) {

    ImageKitProperties {
        if (privateKey.isBlank() != urlEndpoint.isBlank()) {
            throw new IllegalArgumentException("ImageKit needs both IMAGEKIT_PRIVATE_KEY and IMAGEKIT_URL_ENDPOINT");
        }

        if (!folder.matches("[a-z0-9-]+")) {
            throw new IllegalArgumentException("IMAGEKIT_FOLDER can have only small letters, numbers and \"-\"");
        }

        // ImageKit shows the address without a slash, but people often add one.
        urlEndpoint = urlEndpoint.replaceAll("/+$", "");
    }

    boolean isOn() {
        return !privateKey.isBlank();
    }

    /** Leaves the key out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "ImageKitProperties[isOn=%s]".formatted(isOn());
    }
}
