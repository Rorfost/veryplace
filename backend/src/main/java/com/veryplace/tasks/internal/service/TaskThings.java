package com.veryplace.tasks.internal.service;

import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.Thing.TaskInfo;
import com.veryplace.collections.ThingKind;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Open and done tasks for a collection. */
@Component
class TaskThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, title AS name, left(description, %d) AS text, NULL AS url, done_at, due_on, due_time
            FROM tasks
            WHERE deleted_at IS NULL
            """.formatted(TEXT_LENGTH);

    TaskThings(JdbcClient jdbc) {
        super(jdbc, ThingKind.TASK, THINGS);
    }

    @Override
    protected Thing toThing(ResultSet row) throws SQLException {
        TaskInfo task = new TaskInfo(
                row.getTimestamp("done_at") != null,
                row.getObject("due_on", LocalDate.class),
                row.getObject("due_time", LocalTime.class));

        return toThing(row, null, task);
    }
}
