package com.veryplace.collections.internal.service;

import com.veryplace.account.TableFirstItems;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class CollectionFirstItems extends TableFirstItems {

    CollectionFirstItems(JdbcClient jdbc) {
        super(jdbc, "collections");
    }
}
