package com.veryplace.sharing.internal.qrcodes;

import org.springframework.http.MediaType;

/** SVG stays sharp in every size, so it is the best one for printing. PNG works in every app. */
public enum QrCodeFormat {
    SVG,
    PNG;

    MediaType mediaType() {
        return switch (this) {
            case SVG -> MediaType.valueOf("image/svg+xml");
            case PNG -> MediaType.IMAGE_PNG;
        };
    }
}
