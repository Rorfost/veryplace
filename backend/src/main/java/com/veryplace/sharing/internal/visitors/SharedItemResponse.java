package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What a visitor sees first.
 *
 * @param needsPassword the visitor must type a password
 * @param hasOpenLimit the item can be opened only a limited number of times, so the visitor must click first
 * @param targetUrl the page behind a link that needs neither a password nor a click. It is open now
 */
record SharedItemResponse(
        SharedItemKind kind,
        boolean needsPassword,
        boolean hasOpenLimit,
        @Schema(nullable = true) String targetUrl) {}
