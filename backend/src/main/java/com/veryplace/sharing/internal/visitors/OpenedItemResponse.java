package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.internal.texts.OpenedTextResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The content of an item that a visitor just opened. Only the field of its kind has a value.
 *
 * @param targetUrl the page behind a link
 * @param encryptedText a secret. Only the browser can unlock it, with the key from the end of the link
 * @param file where the browser gets the file
 */
record OpenedItemResponse(
        @Schema(nullable = true) String targetUrl,
        @Schema(nullable = true) OpenedTextResponse text,
        @Schema(nullable = true) String encryptedText,
        @Schema(nullable = true) OpenedFileResponse file) {

    static OpenedItemResponse link(String targetUrl) {
        return new OpenedItemResponse(targetUrl, null, null, null);
    }

    static OpenedItemResponse text(OpenedTextResponse text) {
        return new OpenedItemResponse(null, text, null, null);
    }

    static OpenedItemResponse secret(String encryptedText) {
        return new OpenedItemResponse(null, null, encryptedText, null);
    }

    static OpenedItemResponse file(OpenedFileResponse file) {
        return new OpenedItemResponse(null, null, null, file);
    }
}
