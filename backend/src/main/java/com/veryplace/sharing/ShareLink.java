package com.veryplace.sharing;

/**
 * The link to something that also exists without it, such as a file or a note. Only its owner sees it like this.
 *
 * @param url the address that people share
 */
public record ShareLink(SharedItem item, String url) {}
