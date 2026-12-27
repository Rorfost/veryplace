package com.veryplace.notes.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class NoteSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    JdbcClient jdbc;

    @Autowired
    NoteRepository notes;

    @Autowired
    EntityManager entities;

    // What the database accepts

    /** An emoji counts as one character here, and as two in Java. */
    @Test
    void acceptsTheLongestNote() {
        assertThat(insert(Map.of("title", "🌴".repeat(200), "text", "🌴".repeat(100_000))))
                .isNotNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 201})
    void refusesATitleThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("title", "a".repeat(length)));
    }

    @Test
    void refusesATextThatIsTooLong() {
        assertRefused(Map.of("text", "a".repeat(100_001)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"Hello\"", "[]", "null"})
    void refusesAContentThatIsNotANote(String json) {
        assertRefused(Map.of("content", json));
    }

    // What our code finds

    @Test
    void readsANote() {
        UUID id = insert(Map.of("title", "Trip", "text", "Meet at 9", "content", "{\"type\": \"doc\"}"));

        NoteEntity note = notes.findById(id).orElseThrow();

        assertThat(note.getAccountId()).isEqualTo(OWNER);
        assertThat(note.getTitle()).isEqualTo("Trip");
        assertThat(note.getText()).isEqualTo("Meet at 9");
        assertThat(note.getContent()).isEqualTo("{\"type\": \"doc\"}");
        assertThat(note.isPinned()).isFalse();
        assertThat(note.getVersion()).isEqualTo(1);
    }

    /** Nobody has to remember a condition for this, also not for a search by ID. */
    @Test
    void neverFindsANoteInTheTrash() {
        UUID hidden = insert(Map.of());
        jdbc.sql("UPDATE notes SET deleted_at = now() WHERE id = ?")
                .param(hidden)
                .update();

        assertThat(notes.findById(hidden)).isEmpty();
        assertThat(notes.existsById(hidden)).isFalse();
        assertThat(notes.findAll()).extracting(NoteEntity::getId).doesNotContain(hidden);
        assertThat(entities.createQuery("SELECT n FROM NoteEntity n WHERE n.id = :id")
                        .setParameter("id", hidden)
                        .getResultList())
                .isEmpty();
    }

    private void assertRefused(Map<String, Object> values) {
        assertThatThrownBy(() -> insert(values)).isInstanceOf(DataIntegrityViolationException.class);
    }

    /** Saves a correct note with these other values. */
    private UUID insert(Map<String, Object> others) {
        var values = new HashMap<String, Object>(Map.of("title", "A note", "text", "Hello", "content", "{}"));
        values.putAll(others);

        return jdbc.sql("""
                        INSERT INTO notes (account_id, title, content, text)
                        VALUES (:owner, :title, CAST(:content AS JSONB), :text) RETURNING id
                        """)
                .param("owner", OWNER)
                .params(values)
                .query(UUID.class)
                .single();
    }
}
