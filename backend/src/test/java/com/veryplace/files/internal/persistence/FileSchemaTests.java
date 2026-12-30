package com.veryplace.files.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.AppTest;
import com.veryplace.storage.FileKey;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@AppTest
@Transactional
class FileSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FileRepository files;

    @Autowired
    EntityManager entities;

    // What the database accepts

    @Test
    void refusesTheSameKeyTwice() {
        String key = FileKey.create().value();
        insert(Map.of("storage_key", key));

        assertRefused(Map.of("storage_key", key));
    }

    @Test
    void oneLinkCannotBelongToTwoFiles() {
        UUID link = UUID.randomUUID();
        insert(Map.of("shared_item_id", link));

        assertRefused(Map.of("shared_item_id", link));
    }

    /** Nobody can see a file before it arrived, so nobody can delete it. */
    @Test
    void refusesAFileInTheTrashThatNeverArrived() {
        var values = new HashMap<String, Object>();
        values.put("uploaded_at", null);
        values.put("deleted_at", "now");

        assertRefused(values);
    }

    // What our code finds

    /** Nobody has to remember a condition for this, also not for a search by ID. */
    @ParameterizedTest
    @ValueSource(strings = {"uploaded_at", "deleted_at"})
    void neverFindsAFileInTheTrashOrOnItsWay(String column) {
        var values = new HashMap<String, Object>();
        values.put(column, column.equals("deleted_at") ? "now" : null);
        UUID hidden = insert(values);

        assertThat(files.findById(hidden)).isEmpty();
        assertThat(files.existsById(hidden)).isFalse();
        assertThat(files.findAll()).extracting(FileEntity::getId).doesNotContain(hidden);
        assertThat(entities.createQuery("SELECT f FROM FileEntity f WHERE f.id = :id")
                        .setParameter("id", hidden)
                        .getResultList())
                .isEmpty();
    }

    private void assertRefused(Map<String, Object> values) {
        assertThatThrownBy(() -> insert(values)).isInstanceOf(DataIntegrityViolationException.class);
    }

    /** Saves a correct file that arrived, with these other values. "now" is the time of the database. */
    private UUID insert(Map<String, Object> others) {
        var values = new HashMap<String, Object>();
        values.put("account_id", OWNER);
        values.put("storage_key", FileKey.create().value());
        values.put("name", "report.pdf");
        values.put("content_type", "application/pdf");
        values.put("size_bytes", 1000L);
        values.put("sha256", new byte[32]);
        values.put("uploaded_at", "now");
        values.putAll(others);

        values.replaceAll((column, value) -> "now".equals(value) ? java.sql.Timestamp.from(Instant.now()) : value);

        String columns = String.join(", ", values.keySet());
        String places = ":" + String.join(", :", values.keySet());

        return jdbc.sql("INSERT INTO files (%s) VALUES (%s) RETURNING id".formatted(columns, places))
                .params(values)
                .query(UUID.class)
                .single();
    }
}
