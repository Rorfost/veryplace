package com.veryplace.trash;

import com.veryplace.common.ItemsDeleted;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

/**
 * The trash of a module that keeps its items in one table with the columns {@code id}, {@code account_id} and
 * {@code deleted_at}. So the rules about the owner and the time are only here.
 */
@RequiredArgsConstructor
public abstract class TableTrash implements Trash {

    private static final String IS_IN_THE_TRASH = "account_id = :accountId AND deleted_at >= :oldestDeletion";

    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;
    private final TransactionOperations transactions;
    private final TrashKind kind;
    private final String table;

    /** The name of an item in SQL, such as {@code title}. */
    private final String name;

    @Override
    public TrashKind kind() {
        return kind;
    }

    @Override
    public List<TrashedItem> find(UUID accountId, TrashPosition after, int max) {
        String sql = """
                SELECT id, %s AS name, deleted_at FROM %s
                WHERE %s
                    AND (CAST(:afterId AS UUID) IS NULL
                        OR (deleted_at, id) < (CAST(:afterTime AS TIMESTAMPTZ), CAST(:afterId AS UUID)))
                ORDER BY deleted_at DESC, id DESC
                LIMIT :max
                """.formatted(name, table, IS_IN_THE_TRASH);

        return start(sql, accountId)
                .param("afterTime", after == null ? null : Timestamp.from(after.deletedAt()))
                .param("afterId", after == null ? null : after.id())
                .param("max", max)
                .query((row, _) -> new TrashedItem(
                        kind,
                        row.getObject("id", UUID.class),
                        row.getString("name"),
                        row.getTimestamp("deleted_at").toInstant()))
                .list();
    }

    /** When the owner restores the item at the same moment, the first one wins. */
    @Override
    public boolean deleteForever(UUID accountId, UUID itemId) {
        String sql = "%s WHERE %s AND id = :id".formatted(startOfDelete(table), IS_IN_THE_TRASH);

        boolean isDeleted = start(sql, accountId).param("id", itemId).update() == 1;

        if (isDeleted) {
            finish(accountId, List.of(itemId));
        }

        return isDeleted;
    }

    @Override
    public void empty(UUID accountId) {
        String sql = "%s WHERE %s RETURNING id".formatted(startOfDelete(table), IS_IN_THE_TRASH);
        List<UUID> deleted = start(sql, accountId).query(UUID.class).list();

        if (!deleted.isEmpty()) {
            finish(accountId, deleted);
        }
    }

    /**
     * For the job that deletes old items. Looks at the time again, because the owner may take the item out of the trash at
     * the same moment.
     */
    protected final void deleteAfterItsTime(UUID itemId) {
        transactions.executeWithoutResult(
                _ -> jdbc.sql("DELETE FROM %s WHERE id = ? AND deleted_at < ? RETURNING account_id".formatted(table))
                        .params(itemId, Timestamp.from(TrashTime.oldestDeletion()))
                        .query(UUID.class)
                        .optional()
                        .ifPresent(accountId -> finish(accountId, List.of(itemId))));
    }

    private void finish(UUID accountId, List<UUID> itemIds) {
        afterDelete(accountId, itemIds);
        events.publishEvent(new ItemsDeleted(accountId, itemIds));
    }

    /** Only for a kind that has something in another module, such as a link. It runs in the same transaction. */
    protected void afterDelete(UUID accountId, List<UUID> itemIds) {}

    /** Only for a kind that has more than its row, so the row cannot go at once. */
    protected String startOfDelete(String table) {
        return "DELETE FROM " + table;
    }

    private JdbcClient.StatementSpec start(String sql, UUID accountId) {
        return jdbc.sql(sql)
                .param("accountId", accountId)
                .param("oldestDeletion", Timestamp.from(TrashTime.oldestDeletion()));
    }
}
