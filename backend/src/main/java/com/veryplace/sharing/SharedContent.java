package com.veryplace.sharing;

/**
 * What the owner sees of a short link or a shared text in a list of other modules. A visitor may see the name and the text
 * only when the link has no password and no limit.
 *
 * @param url the address that people share
 * @param name the title of a text, or the name of a link. Without one, the start of the text or the website
 * @param text the start of a text, or the website of a link that has a name. Can be empty
 */
public record SharedContent(SharedItem item, String url, String name, String text) {}
