package com.veryplace.sharing.internal.persistence;

import java.util.UUID;

/**
 * What a list shows of one text.
 *
 * @param title empty when the text has no title
 * @param start the first part of the content
 */
public record TextPreview(UUID sharedItemId, String title, String start, TextFormat format) {}
