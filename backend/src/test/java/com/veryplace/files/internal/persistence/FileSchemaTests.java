package com.veryplace.files.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.storage.FileKey;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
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

    @ParameterizedTest
    @CsvSource({"size_bytes, 1", "size_bytes, 20971520"})
    void acceptsTheSmallestAndTheLargestFile(String column, long value) {
        assertThat(insert(Map.of(column, value))).isNotNull();
    }

    /** An emoji counts as one character here, and as two in Java. */
    @Test
    void acceptsTheLongestName() {
        assertThat(insert(Map.of("name", "🌴".repeat(255)))).isNotNull();
    }

    @Test
    void acceptsTwoFilesWithTheSameName() {
        insert(Map.of("name", "report.pdf"));

        assertThat(insert(Map.of("name", "report.pdf"))).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 20971521})
    void refusesAnEmptyOrTooLargeFile(long size) {
        assertRefused(Map.of("size_bytes", size));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 256})
    void refusesANameThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("name", "a".repeat(length)));
    }

    @Test
    void refusesAChecksumThatIsNotComplete() {
        assertRefused(Map.of("sha256", new byte[31]));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "https://ik.imagekit.io/x/0123456789abcdef", "0123456789ABCDEF0123456789ABCDEF"})
    void refusesEverythingThatIsNotOurOwnKey(String key) {
        assertRefused(Map.of("storage_key", key));
    }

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

    @Test
    void readsAFileThatArrived() {
        FileKey key = FileKey.create();
        UUID id = insert(Map.of("storage_key", key.value(), "name", "Résumé.pdf", "size_bytes", 1234));

        FileEntity file = files.findById(id).orElseThrow();

        assertThat(file.getAccountId()).isEqualTo(OWNER);
        assertThat(file.getStorageKey()).isEqualTo(key);
        assertThat(file.getName()).isEqualTo("Résumé.pdf");
        assertThat(file.getContentType()).isEqualTo("application/pdf");
        assertThat(file.getSizeBytes()).isEqualTo(1234);
        assertThat(file.getSha256()).hasSize(32);
        assertThat(file.getUploadedAt()).isBeforeOrEqualTo(Instant.now().plusSeconds(5));
    }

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

    @Test
    void savesANewFile() {
        var file = new FileEntity(OWNER, FileKey.create(), "goa.jpg", "image/jpeg", 42, new byte[32]);

        files.saveAndFlush(file);

        assertThat(file.getId().version()).isEqualTo(7);
        assertThat(jdbc.sql("SELECT uploaded_at IS NULL AND deleted_at IS NULL FROM files WHERE id = ?")
                        .param(file.getId())
                        .query(Boolean.class)
                        .single())
                .isTrue();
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
