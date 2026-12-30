package com.veryplace.collections.internal.service;

import com.veryplace.account.TableRemover;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * The database deletes the places together with their collections. The ticks can be in collections of other people. What this
 * person added to them stays there.
 */
@Component
class CollectionRemover extends TableRemover {

    CollectionRemover(JdbcClient jdbc) {
        super(jdbc, "collection_ticks", "collections");
    }

    @Override
    public void removeAll(UUID accountId) {
        super.removeAll(accountId);

        forgetPerson(accountId, "collection_things", "added_by");
        forgetPerson(accountId, "collection_history", "added_by");
        forgetPerson(accountId, "collection_history", "person_id");
        forgetPerson(accountId, "collection_waiting_things", "person_id");
    }
}
