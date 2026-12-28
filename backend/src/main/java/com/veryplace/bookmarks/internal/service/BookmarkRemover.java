package com.veryplace.bookmarks.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class BookmarkRemover extends TableRemover {

    BookmarkRemover(JdbcClient jdbc) {
        super(jdbc, "bookmarks", "bookmark_folders");
    }
}
