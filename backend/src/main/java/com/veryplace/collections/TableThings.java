package com.veryplace.collections;

import com.veryplace.collections.Thing.FileInfo;
import com.veryplace.collections.Thing.TaskInfo;
import com.veryplace.collections.internal.service.ThingNotFoundException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;

/** The things of a module that keeps them in the database. So the rule about the owner is only here. */
@RequiredArgsConstructor
public abstract class TableThings implements Things {

    /** Enough for the two lines that the page shows. */
    protected static final int TEXT_LENGTH = 200;

    private final JdbcClient jdbc;
    private final ThingKind kind;
    private final String table;

    /**
     * All things of this kind in SQL, without the ones in the trash. It needs the columns {@code id},
     * {@code account_id}, {@code name}, {@code text} and {@code url}, and the ones that {@link #toThing} reads.
     */
    private final String things;

    @Override
    public ThingKind kind() {
        return kind;
    }

    @Override
    public List<Thing> find(UUID ownerId, Collection<UUID> thingIds) {
        return find(ownerId, thingIds, (row, _) -> toThing(row));
    }

    protected final List<Thing> find(UUID ownerId, Collection<UUID> thingIds, RowMapper<Thing> toThing) {
        return start("*", ownerId, thingIds).query(toThing).list();
    }

    @Override
    public Set<UUID> findExisting(UUID ownerId, Collection<UUID> thingIds) {
        return start("id", ownerId, thingIds).query(UUID.class).set();
    }

    @Override
    public Optional<UUID> findOwner(UUID thingId) {
        return jdbc.sql("SELECT account_id FROM (%s) AS things WHERE id = ?".formatted(things))
                .param(thingId)
                .query(UUID.class)
                .optional();
    }

    @Override
    public void moveToTrash(UUID ownerId, Collection<UUID> thingIds) {
        jdbc.sql("""
                        UPDATE %s SET deleted_at = now()
                        WHERE account_id = :ownerId AND id = ANY(:ids) AND deleted_at IS NULL
                        """.formatted(table))
                .param("ownerId", ownerId)
                .param("ids", new SqlArrayValue("uuid", thingIds.toArray()))
                .update();
    }

    /**
     * For {@link #copy} of a kind that is only a row. Call it in a transaction.
     *
     * @param sql gets {@code :accountId}, {@code :thingId} and {@code :ownerId}, and returns the ID of the copy
     */
    protected final void copyRow(String sql, UUID accountId, UUID thingId, UUID ownerId, Consumer<UUID> afterCopy) {
        UUID copyId = jdbc.sql(sql)
                .param("accountId", accountId)
                .param("thingId", thingId)
                .param("ownerId", ownerId)
                .query(UUID.class)
                .optional()
                .orElseThrow(ThingNotFoundException::new);

        afterCopy.accept(copyId);
    }

    /**
     * For {@link #save} of a kind that is only a row.
     *
     * @param columns what the copy gets, such as "title, description". Everything else is as in a new thing
     */
    protected final Map<UUID, UUID> saveRows(String columns, UUID ownerId, Collection<UUID> thingIds, UUID accountId) {
        Map<UUID, UUID> copies = new HashMap<>();

        // One question for all of them, because a collection can have hundreds of things.
        jdbc.sql("""
                        WITH picked AS MATERIALIZED (
                            SELECT id AS original_id, uuidv7() AS copy_id FROM %1$s
                            WHERE account_id = :ownerId AND id = ANY(:ids) AND deleted_at IS NULL
                        ), saved AS (
                            INSERT INTO %1$s (id, account_id, %2$s)
                            SELECT copy_id, :accountId, %2$s FROM %1$s JOIN picked ON original_id = id
                        )
                        SELECT original_id, copy_id FROM picked
                        """.formatted(table, columns))
                .param("ownerId", ownerId)
                .param("ids", new SqlArrayValue("uuid", thingIds.toArray()))
                .param("accountId", accountId)
                .query(row -> {
                    copies.put(row.getObject("original_id", UUID.class), row.getObject("copy_id", UUID.class));
                });

        return copies;
    }

    /** Only for a kind that has more to show, such as the size of a file. */
    protected Thing toThing(ResultSet row) throws SQLException {
        return toThing(row, null, null);
    }

    protected final Thing toThing(ResultSet row, FileInfo file, TaskInfo task) throws SQLException {
        return new Thing(
                kind,
                row.getObject("id", UUID.class),
                row.getString("name"),
                row.getString("text"),
                row.getString("url"),
                file,
                task);
    }

    /** One parameter with all IDs, because many parameters have a limit. */
    private JdbcClient.StatementSpec start(String columns, UUID ownerId, Collection<UUID> thingIds) {
        return jdbc.sql("SELECT %s FROM (%s) AS things WHERE account_id = :ownerId AND id = ANY(:ids)"
                        .formatted(columns, things))
                .param("ownerId", ownerId)
                .param("ids", new SqlArrayValue("uuid", thingIds.toArray()));
    }
}
