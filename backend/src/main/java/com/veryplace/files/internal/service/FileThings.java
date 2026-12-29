package com.veryplace.files.internal.service;

import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.Thing.FileInfo;
import com.veryplace.collections.ThingKind;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Files for a collection. */
@Component
class FileThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, name, NULL AS text, NULL AS url, content_type, size_bytes
            FROM files
            WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL
            """;

    FileThings(JdbcClient jdbc) {
        super(jdbc, ThingKind.FILE, THINGS);
    }

    @Override
    protected Thing toThing(ResultSet row) throws SQLException {
        FileInfo file = new FileInfo(row.getString("content_type"), row.getLong("size_bytes"));

        return toThing(row, file, null);
    }
}
