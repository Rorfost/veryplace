package com.veryplace.files.internal.service;

import java.util.List;
import java.util.UUID;

/**
 * One page of the files of a user.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record FilePage(List<FileDetails> files, UUID nextCursor) {}
