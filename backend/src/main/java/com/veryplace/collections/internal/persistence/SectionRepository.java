package com.veryplace.collections.internal.persistence;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** The headings in collections. Lock the collection before every change, as for {@link PlaceRepository}. */
@Repository
@RequiredArgsConstructor
public class SectionRepository {

    private final JdbcClient jdbc;

    /** In the order of the user. */
    public List<Section> findIn(UUID collectionId) {
        return jdbc.sql("SELECT id, title FROM collection_sections WHERE collection_id = ? ORDER BY position, id")
                .param(collectionId)
                .query(Section.class)
                .list();
    }

    /** At the end of the collection. */
    public Section add(UUID collectionId, String title) {
        return jdbc.sql("""
                        INSERT INTO collection_sections (collection_id, title, position)
                        SELECT :collectionId, :title, COALESCE(max(position), 0) + 1
                        FROM collection_sections WHERE collection_id = :collectionId
                        RETURNING id, title
                        """)
                .param("collectionId", collectionId)
                .param("title", title)
                .query(Section.class)
                .single();
    }

    public void rename(UUID sectionId, String title) {
        jdbc.sql("UPDATE collection_sections SET title = ? WHERE id = ?")
                .params(title, sectionId)
                .update();
    }

    /** @param sectionIds all sections of one collection, in their new order */
    public void sort(List<UUID> sectionIds) {
        jdbc.sql("""
                        UPDATE collection_sections s SET position = sorted.position
                        FROM unnest(?) WITH ORDINALITY AS sorted (id, position)
                        WHERE s.id = sorted.id AND s.position <> sorted.position
                        """).param(new SqlArrayValue("uuid", sectionIds.toArray())).update();
    }

    /** Move its things to another section first. */
    public void delete(UUID sectionId) {
        jdbc.sql("DELETE FROM collection_sections WHERE id = ?")
                .param(sectionId)
                .update();
    }
}
