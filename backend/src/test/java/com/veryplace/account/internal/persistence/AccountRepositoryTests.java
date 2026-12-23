package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class AccountRepositoryTests {

    @Autowired
    AccountRepository accounts;

    @Autowired
    EntityManager entityManager;

    @Autowired
    JdbcClient jdbc;

    @Test
    void savesNewAccount() {
        var id = save("raj@example.com", "Raj");

        assertThat(id.version()).isEqualTo(7);
        assertThat(row(id))
                .containsEntry("email", "raj@example.com")
                .containsEntry("name", "Raj")
                .containsEntry("password_hash", "hash")
                .containsEntry("email_verified_at", null)
                .containsEntry("deleted_at", null)
                .hasEntrySatisfying("created_at", value -> assertThat(value).isNotNull())
                .hasEntrySatisfying("updated_at", value -> assertThat(value).isNotNull());
    }

    @Test
    void readsAccountBack() {
        var id = save("raj@example.com", "Raj");

        assertThat(accounts.findById(id)).hasValueSatisfying(account -> {
            assertThat(account.getId()).isEqualTo(id);
            assertThat(account.getEmail()).isEqualTo("raj@example.com");
            assertThat(account.getName()).isEqualTo("Raj");
        });
    }

    @Test
    void savesAndFindsEmailInAnyLetterCase() {
        var id = save(" Raj@Example.COM ", "Raj");

        assertThat(row(id)).containsEntry("email", "raj@example.com");

        assertThat(accounts.findByEmail("RAJ@example.com "))
                .hasValueSatisfying(account -> assertThat(account.getId()).isEqualTo(id));

        assertThat(accounts.findByEmail("someone@example.com")).isEmpty();
    }

    // For example: the user changes their name while another request confirms their email.
    @Test
    void savesOnlyTheColumnsThatChanged() {
        var id = save("raj@example.com", "Raj");
        var account = accounts.findById(id).orElseThrow();

        jdbc.sql("UPDATE accounts SET email_verified_at = now() WHERE id = ?")
                .param(id)
                .update();

        ReflectionTestUtils.setField(account, "name", "Raj Patel");
        accounts.flush();

        assertThat(row(id))
                .containsEntry("name", "Raj Patel")
                .hasEntrySatisfying(
                        "email_verified_at", value -> assertThat(value).isNotNull());
    }

    private UUID save(String email, String name) {
        var id = accounts.saveAndFlush(new AccountEntity(email, name, "hash")).getId();

        // Forget the saved object, so the next read really comes from the database.
        entityManager.clear();

        return id;
    }

    private Map<String, Object> row(UUID id) {
        return jdbc.sql("SELECT * FROM accounts WHERE id = ?").param(id).query().singleRow();
    }
}
