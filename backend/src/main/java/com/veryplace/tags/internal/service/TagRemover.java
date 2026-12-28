package com.veryplace.tags.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class TagRemover extends TableRemover {

    TagRemover(JdbcClient jdbc) {
        super(jdbc, "tags");
    }
}
