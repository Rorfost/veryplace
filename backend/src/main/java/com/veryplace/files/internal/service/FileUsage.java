package com.veryplace.files.internal.service;

/**
 * How much space the files of one user take.
 *
 * @param isOn {@code false} when nobody can upload or download files now
 * @param usedBytes all files, together with the trash
 * @param maxBytes {@code null} when this user has no limit
 */
public record FileUsage(boolean isOn, long usedBytes, long trashBytes, Long maxBytes) {}
