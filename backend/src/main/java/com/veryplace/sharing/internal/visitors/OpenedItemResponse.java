package com.veryplace.sharing.internal.visitors;

/**
 * The content of an item that a visitor just opened.
 *
 * @param targetUrl the page behind the link
 */
record OpenedItemResponse(String targetUrl) {}
