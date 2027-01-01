package com.veryplace.community.internal.service;

import com.veryplace.account.TableRemover;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The database deletes the rows of the followers together with the followed account. */
@Component
class CommunityRemover extends TableRemover {

    CommunityRemover(JdbcClient jdbc) {
        super(jdbc, "people_followers", "collection_thanks", "collection_saves");
    }
}
