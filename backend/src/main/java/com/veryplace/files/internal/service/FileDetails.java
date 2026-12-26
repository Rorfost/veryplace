package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FileEntity;

/**
 * A file together with its link.
 *
 * @param share {@code null} when the file is private
 */
public record FileDetails(FileEntity file, FileShare share) {}
