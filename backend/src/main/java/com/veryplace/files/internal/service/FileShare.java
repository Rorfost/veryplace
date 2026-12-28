package com.veryplace.files.internal.service;

import com.veryplace.sharing.SharedItem;

/**
 * The link to a file, the way its owner sees it.
 *
 * @param url the address that people share
 */
public record FileShare(SharedItem item, String url) {}
