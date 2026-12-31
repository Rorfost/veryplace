package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.sharing.SharingService;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted collections. Deletes them for good after their time in the trash. The things in them stay. */
@Service
class CollectionTrash extends TableTrash {

    private static final String OLD_COLLECTIONS = "delete-old-collections";

    private static final int AT_ONCE = 1000;

    private final CollectionRepository collections;
    private final SharingService sharing;
    private final DueWork dueWork;

    CollectionTrash(
            JdbcClient jdbc,
            ApplicationEventPublisher events,
            TransactionOperations transactions,
            CollectionRepository collections,
            SharingService sharing,
            DueWork dueWork) {

        super(jdbc, events, transactions, TrashKind.COLLECTION, "collections", "name");
        this.collections = collections;
        this.sharing = sharing;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_COLLECTIONS)
    public void deleteOldCollections() {
        dueWork.run(
                OLD_COLLECTIONS,
                collections.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE),
                this::deleteAfterItsTime);
    }

    @Override
    protected void afterDelete(UUID accountId, List<UUID> collectionIds) {
        sharing.deleteLinksTo(accountId, collectionIds);
    }
}
