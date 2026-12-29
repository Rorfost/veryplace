package com.veryplace.collections.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the places together with their collections. */
@Component
class CollectionRemover extends TableRemover {

    CollectionRemover(JdbcClient jdbc) {
        super(jdbc, "collections");
    }
}
