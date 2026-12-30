package com.veryplace.collections.internal.service;

import com.veryplace.account.TableRemover;
import com.veryplace.collections.internal.persistence.WorkRepository;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * The database deletes the places together with their collections. The ticks can be in collections of other people. What this
 * person added to them stays there.
 */
@Component
class CollectionRemover extends TableRemover {

    private final WorkRepository work;

    CollectionRemover(JdbcClient jdbc, WorkRepository work) {
        super(jdbc, "collection_ticks", "collection_followers", "collections");
        this.work = work;
    }

    @Override
    public void removeAll(UUID accountId) {
        super.removeAll(accountId);

        forgetPerson(accountId, "collection_things", "added_by");
        forgetPerson(accountId, "collection_things", "news_by");
        forgetPerson(accountId, "collection_history", "added_by");
        forgetPerson(accountId, "collection_history", "person_id");
        forgetPerson(accountId, "collection_waiting_things", "person_id");
        work.forgetPerson(accountId);
        forgetPerson(accountId, "collection_work", "given_by");
    }
}
