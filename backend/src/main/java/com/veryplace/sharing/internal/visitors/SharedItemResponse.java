package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a visitor sees first.
 *
 * @param needsPassword the visitor must type a password
 * @param hasOpenLimit the item can be opened only a limited number of times, so the visitor must click first
 * @param website where a link of a guest goes, such as "example.com". Nobody knows who made it, so the visitor must see
 *     this and click first
 * @param targetUrl the page behind a link that needs neither a password nor a click. It is open now
 * @param file what a visitor can download. Empty while the visitor still needs a password, because the name can say a lot
 * @param collects the link does not show a collection. People add something to it
 */
record SharedItemResponse(
        SharedItemKind kind,
        boolean needsPassword,
        boolean hasOpenLimit,
        @Schema(nullable = true) String website,
        @Schema(nullable = true) String targetUrl,
        @Schema(nullable = true) SharedFileResponse file,
        boolean collects) {}
