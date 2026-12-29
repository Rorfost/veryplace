package com.veryplace.collections;

import com.veryplace.collections.Thing.FileInfo;
import com.veryplace.collections.Thing.TaskInfo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
