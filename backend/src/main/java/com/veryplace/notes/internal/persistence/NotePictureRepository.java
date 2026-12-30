package com.veryplace.notes.internal.persistence;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Which notes may show which pictures. The pictures themselves are in the module {@code files}. */
@Repository
@RequiredArgsConstructor
public class NotePictureRepository {

    private final JdbcClient jdbc;

    public void add(UUID noteId, UUID pictureId) {
        jdbc.sql("INSERT INTO note_pictures (note_id, picture_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(noteId, pictureId)
                .update();
    }

    /** The owner copied a picture from one own note into another one. */
    public void addFromOtherNotes(UUID noteId, UUID ownerId, Collection<UUID> pictureIds) {
        jdbc.sql("""
                        INSERT INTO note_pictures (note_id, picture_id)
                        SELECT DISTINCT CAST(:noteId AS UUID), p.picture_id
                        FROM note_pictures p JOIN notes n ON n.id = p.note_id
                        WHERE n.account_id = :ownerId AND p.picture_id = ANY(:ids)
                        ON CONFLICT DO NOTHING
                        """)
                .param("noteId", noteId)
                .param("ownerId", ownerId)
                .param("ids", new SqlArrayValue("uuid", pictureIds.toArray()))
                .update();
    }

    public Set<UUID> findIn(UUID noteId) {
        return jdbc.sql("SELECT picture_id FROM note_pictures WHERE note_id = ?")
                .param(noteId)
                .query(UUID.class)
                .set();
    }

    public boolean isIn(UUID noteId, UUID pictureId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM note_pictures WHERE note_id = ? AND picture_id = ?)")
                .params(noteId, pictureId)
                .query(Boolean.class)
                .single();
    }

    /** Also the ones in an old version, and in a note in the trash. Both can come back. */
    public Set<UUID> findUsed(Collection<UUID> pictureIds) {
        return jdbc.sql("""
                        SELECT p.picture_id FROM note_pictures p JOIN notes n ON n.id = p.note_id
                        WHERE p.picture_id = ANY(:ids)
                            AND (strpos(n.content::TEXT, p.picture_id::TEXT) > 0
                                OR EXISTS (
                                    SELECT 1 FROM note_versions v
                                    WHERE v.note_id = p.note_id AND strpos(v.content::TEXT, p.picture_id::TEXT) > 0))
                        """)
                .param("ids", new SqlArrayValue("uuid", pictureIds.toArray()))
                .query(UUID.class)
                .set();
    }

    public void forget(Collection<UUID> pictureIds) {
        jdbc.sql("DELETE FROM note_pictures WHERE picture_id = ANY(:ids)")
                .param("ids", new SqlArrayValue("uuid", pictureIds.toArray()))
                .update();
    }

    /** The content of a note that is not on any screen yet, such as a new copy. */
    public String findContent(UUID noteId) {
        return jdbc.sql("SELECT content FROM notes WHERE id = ?")
                .param(noteId)
                .query(String.class)
                .single();
    }

    public void changeContent(UUID noteId, String content) {
        jdbc.sql("UPDATE notes SET content = CAST(? AS JSONB) WHERE id = ?")
                .params(content, noteId)
                .update();
    }
}
