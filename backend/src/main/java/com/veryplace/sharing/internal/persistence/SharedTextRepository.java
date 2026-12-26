package com.veryplace.sharing.internal.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SharedTextRepository extends JpaRepository<SharedTextEntity, UUID> {

    /** For lists. The database sends only the start of each text, because 20 long ones would be slow. */
    @Query("""
            SELECT new com.veryplace.sharing.internal.persistence.TextPreview(
                t.sharedItemId, t.title, SUBSTRING(t.content, 1, :length), t.format)
            FROM SharedTextEntity t
            WHERE t.sharedItemId IN :ids
            """)
    List<TextPreview> findPreviews(Collection<UUID> ids, int length);
}
