package com.veryplace.collections.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the places together with their collections. The ticks can be in collections of other people. */
@Component
class CollectionRemover extends TableRemover {

    CollectionRemover(JdbcClient jdbc) {
        super(jdbc, "collection_ticks", "collections");
    }
}
