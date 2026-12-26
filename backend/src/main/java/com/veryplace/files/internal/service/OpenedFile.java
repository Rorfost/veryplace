package com.veryplace.files.internal.service;

import java.io.InputStream;

/**
 * A file on its way to a visitor.
 *
 * @param content comes from the storage while you read it. Always close it
 */
public record OpenedFile(String name, String contentType, long sizeBytes, InputStream content) {}
