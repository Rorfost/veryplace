package com.veryplace.files.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.TableThings;
import com.veryplace.collections.Thing;
import com.veryplace.collections.Thing.FileInfo;
import com.veryplace.collections.ThingKind;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.files.internal.persistence.FileWithLink;
import com.veryplace.sharing.SharingService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Files for a collection. */
@Component
class FileThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, name, NULL AS text, NULL AS url, content_type, size_bytes
            FROM files
            WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL AND NOT is_waiting AND NOT is_part
            """;

    private final FileRepository files;
    private final SharingService sharing;
    private final FileCopies copies;

    FileThings(JdbcClient jdbc, FileRepository files, SharingService sharing, FileCopies copies) {
        super(jdbc, ThingKind.FILE, "files", THINGS);

        this.files = files;
        this.sharing = sharing;
        this.copies = copies;
    }

    @Override
    public void copy(UUID accountId, UUID fileId, UUID ownerId, Consumer<UUID> afterCopy) {
        copies.copy(accountId, fileId, ownerId, afterCopy);
    }

    @Override
    public Map<UUID, UUID> save(UUID ownerId, Collection<UUID> fileIds, UUID accountId) {
        return copies.save(ownerId, fileIds, accountId);
    }

    /** The same rules as for the link of a single file, see {@link FileShareService#share}. */
    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> fileIds) {
        Map<UUID, HiddenReason> hidden = new HashMap<>();

        for (UUID blocked : findBlocked(fileIds)) {
            hidden.put(blocked, HiddenReason.BLOCKED);
        }

        find(ownerId, fileIds).stream()
                .filter(file -> ProgramNames.isProgram(file.name()))
                .forEach(file -> hidden.put(file.id(), HiddenReason.PROGRAM));

        return hidden;
    }

    /** Asks for all files at once, because a collection can have hundreds of them. */
    private Set<UUID> findBlocked(Collection<UUID> fileIds) {
        List<FileWithLink> sameContent = files.findLinksWithContentOf(fileIds);
        Set<UUID> blockedLinks = sharing.findBlockedAmong(
                sameContent.stream().map(FileWithLink::linkId).toList());

        return sameContent.stream()
                .filter(file -> file.isBlockedForever() || blockedLinks.contains(file.linkId()))
                .map(FileWithLink::fileId)
                .collect(Collectors.toSet());
    }

    @Override
    protected Thing toThing(ResultSet row) throws SQLException {
        FileInfo file = new FileInfo(row.getString("content_type"), row.getLong("size_bytes"));

        return toThing(row, file, null);
    }
}
