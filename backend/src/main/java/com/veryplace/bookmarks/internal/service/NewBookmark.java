package com.veryplace.bookmarks.internal.service;

/**
 * A bookmark that is not saved yet.
 *
 * @param url as the user typed it
 * @param title empty when the website should say it
 * @param description empty when there is nothing more to say
 */
public record NewBookmark(String url, String title, String description) {}
