package com.veryplace.sharing.internal.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The content of one shared secret. Its rules are in {@link SharedItemEntity}. */
@Entity
@Table(name = "shared_secrets")
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SharedSecretEntity {

    @Id
    private UUID sharedItemId;

    /** Only the owner sees it. Empty when the secret has no label. A query reads it, and not this class. */
    @SuppressWarnings("unused")
    private String label;

    /** Nobody can read it without the key, and we do not have the key. Empty after somebody opened it, or after its end. */
    private String encryptedText;

    /** Empty when nobody opened it. A query reads it, and not this class. */
    @SuppressWarnings("unused")
    private Instant openedAt;

    public SharedSecretEntity(UUID sharedItemId, String label, String encryptedText) {
        this.sharedItemId = sharedItemId;
        this.label = label;
        this.encryptedText = encryptedText;
    }

    /** Gives the secret away and forgets it. Empty when it is already gone. */
    public Optional<String> open() {
        if (encryptedText == null) {
            return Optional.empty();
        }

        String opened = encryptedText;

        encryptedText = null;
        openedAt = Instant.now();

        return Optional.of(opened);
    }
}
