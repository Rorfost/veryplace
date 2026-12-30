package com.veryplace.sharing;

import java.util.UUID;

/**
 * Everything in a short link or a shared text, and not only its start as in {@link SharedContent}.
 *
 * @param title only for a text that has one
 * @param text only for a text
 * @param isCode only for a text
 * @param targetUrl only for a short link
 */
public record WholeContent(UUID id, String title, String text, boolean isCode, String targetUrl) {}
