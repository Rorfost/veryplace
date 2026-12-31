package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.OpenedNoteResponse;
import com.veryplace.sharing.internal.texts.OpenedTextResponse;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The content of an item that a visitor just opened. Only the field of its kind has a value.
 *
 * @param targetUrl the page behind a link
 * @param encryptedText a secret. Only the browser can unlock it, with the key from the end of the link
 * @param file where the browser gets the file
 * @param note the title and the text of a note, as they are now
 * @param collection the key to everything in a collection
 * @param editKey send it in the header "X-Visit-Key" to "/joined-things", to edit a note or a collection with an own
 *     account. Empty when visitors can only view it
 * @param saveKey send it in the header "X-Visit-Key" to "/saved-copies/from-link", to save an own copy of a note or a file.
 *     Empty when the owner does not want this. For a collection, use its own key
 */
record OpenedItemResponse(
        @Schema(nullable = true) String targetUrl,
        @Schema(nullable = true) OpenedTextResponse text,
        @Schema(nullable = true) String encryptedText,
        @Schema(nullable = true) OpenedFileResponse file,
        @Schema(nullable = true) OpenedNoteResponse note,
        @Schema(nullable = true) OpenedCollectionResponse collection,
        @Schema(nullable = true) String editKey,
        @Schema(nullable = true) String saveKey) {

    static OpenedItemResponse link(String targetUrl) {
        return new OpenedItemResponse(targetUrl, null, null, null, null, null, null, null);
    }

    static OpenedItemResponse text(OpenedTextResponse text) {
        return new OpenedItemResponse(null, text, null, null, null, null, null, null);
    }

    static OpenedItemResponse secret(String encryptedText) {
        return new OpenedItemResponse(null, null, encryptedText, null, null, null, null, null);
    }

    static OpenedItemResponse file(OpenedFileResponse file, String saveKey) {
        return new OpenedItemResponse(null, null, null, file, null, null, null, saveKey);
    }

    static OpenedItemResponse note(OpenedNoteResponse note, String editKey, String saveKey) {
        return new OpenedItemResponse(null, null, null, null, note, null, editKey, saveKey);
    }

    static OpenedItemResponse collection(OpenedCollectionResponse collection, String editKey) {
        return new OpenedItemResponse(null, null, null, null, null, collection, editKey, null);
    }
}
