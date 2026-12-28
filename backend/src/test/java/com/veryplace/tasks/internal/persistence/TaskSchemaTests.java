package com.veryplace.tasks.internal.persistence;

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
class TaskSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TaskRepository tasks;

    @Autowired
    EntityManager entities;

    // What the database accepts

    /** An emoji counts as one character here, and as two in Java. */
    @Test
    void acceptsTheLongestTask() {
        assertThat(insert(Map.of("title", "🌴".repeat(200), "description", "🌴".repeat(5000))))
                .isNotNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 201})
    void refusesATitleThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("title", "a".repeat(length)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5001})
    void refusesADescriptionThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("description", "a".repeat(length)));
    }

    // What our code finds

    @Test
    void readsATask() {
        TaskEntity task = tasks.findById(insert(Map.of("title", "Pay rent", "description", "By card")))
                .orElseThrow();

        assertThat(task.getAccountId()).isEqualTo(OWNER);
        assertThat(task.getTitle()).isEqualTo("Pay rent");
        assertThat(task.getDescription()).isEqualTo("By card");
        assertThat(task.getDoneAt()).isNull();
        assertThat(task.getCreatedAt()).isNotNull();
    }

    /** Nobody has to remember a condition for this, also not for a search by ID. */
    @Test
    void neverFindsATaskInTheTrash() {
        UUID hidden = insert(Map.of());
        jdbc.sql("UPDATE tasks SET deleted_at = now() WHERE id = ?")
                .param(hidden)
                .update();

        assertThat(tasks.findById(hidden)).isEmpty();
        assertThat(tasks.existsById(hidden)).isFalse();
        assertThat(tasks.findAll()).extracting(TaskEntity::getId).doesNotContain(hidden);
        assertThat(entities.createQuery("SELECT t FROM TaskEntity t WHERE t.id = :id")
                        .setParameter("id", hidden)
                        .getResultList())
                .isEmpty();
    }

    private void assertRefused(Map<String, Object> values) {
        assertThatThrownBy(() -> insert(values)).isInstanceOf(DataIntegrityViolationException.class);
    }

    /** Saves a correct task with these other values. */
    private UUID insert(Map<String, Object> others) {
        var values = new HashMap<String, Object>(Map.of("title", "A task", "description", "More"));
        values.putAll(others);

        return jdbc.sql("""
                        INSERT INTO tasks (account_id, title, description)
                        VALUES (:owner, :title, :description) RETURNING id
                        """)
                .param("owner", OWNER)
                .params(values)
                .query(UUID.class)
                .single();
    }
}
