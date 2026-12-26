package com.veryplace.sharing;

/**
 * What a visitor sees of a shared file before the download.
 *
 * @param contentType such as "image/png". Only for an icon, because nobody checked it
 */
public record SharedFile(String name, String contentType, long sizeBytes) {}
