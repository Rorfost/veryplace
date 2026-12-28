package com.veryplace.bookmarks.internal.service;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class BookmarkFirstItems extends TableFirstItems {

    BookmarkFirstItems(JdbcClient jdbc) {
        super(jdbc, "bookmarks");
    }
}
