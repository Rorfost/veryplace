package com.veryplace.files.internal.service;

import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted files. {@link FileCleanup} deletes them for good. */
@Component
class FileTrash extends TableTrash {

    FileTrash(JdbcClient jdbc, ApplicationEventPublisher events, TransactionOperations transactions) {
        super(jdbc, events, transactions, TrashKind.FILE, "files", "name");
    }

    /**
     * Only ends the time in the trash, because the content must leave the storage before its row goes. From now on, the
     * file is gone for its owner, and {@link FileCleanup} does the rest within an hour.
     */
    @Override
    protected String startOfDelete(String table) {
        return "UPDATE files SET deleted_at = to_timestamp(0)";
    }
}
