package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.internal.texts.OpenedTextResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The content of an item that a visitor just opened. Only the field of its kind has a value.
 *
 * @param targetUrl the page behind a link
 */
record OpenedItemResponse(
        @Schema(nullable = true) String targetUrl,
        @Schema(nullable = true) OpenedTextResponse text) {

    static OpenedItemResponse link(String targetUrl) {
        return new OpenedItemResponse(targetUrl, null);
    }

    static OpenedItemResponse text(OpenedTextResponse text) {
        return new OpenedItemResponse(null, text);
    }
}
