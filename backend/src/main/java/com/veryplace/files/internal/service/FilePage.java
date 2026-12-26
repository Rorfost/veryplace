package com.veryplace.files.internal.service;

import com.veryplace.files.internal.persistence.FileEntity;
import java.util.List;
import java.util.UUID;

/**
 * One page of the files of a user.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record FilePage(List<FileEntity> files, UUID nextCursor) {}
