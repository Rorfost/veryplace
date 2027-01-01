package com.veryplace.comments.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The words of somebody who leaves go too, also in the collections of other people. */
@Component
class CommentRemover extends TableRemover {

    CommentRemover(JdbcClient jdbc) {
        super(jdbc, "collection_comments");
    }
}
