package com.veryplace.notes.internal.service;

import com.veryplace.common.BrokenRule;
import com.veryplace.notes.internal.persistence.NoteFolder;
import com.veryplace.notes.internal.persistence.NoteFolderEntity;
import com.veryplace.notes.internal.persistence.NoteFolderList;
import com.veryplace.notes.internal.persistence.NoteFolderRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The folders for the notes of a user. */
@Service
@RequiredArgsConstructor
public class NoteFolderService {

    /** The website shows all folders at once. */
    public static final int MAX_FOLDERS = 200;

    private static final String UNIQUE_NAME = "note_folders_name_unique";

    private final NoteFolderRepository folders;
    private final NoteFolderList list;

    @Transactional(readOnly = true)
    public List<NoteFolder> findAll(UUID accountId) {
        return list.find(accountId);
    }

    @Transactional
    public NoteFolderEntity create(UUID accountId, String name) {
        if (folders.countByAccountId(accountId) >= MAX_FOLDERS) {
            throw new TooManyNoteFoldersException();
        }

        return save(new NoteFolderEntity(accountId, name));
    }

    @Transactional
    public NoteFolderEntity rename(UUID accountId, UUID folderId, String name) {
        NoteFolderEntity folder =
                folders.findByIdAndAccountId(folderId, accountId).orElseThrow(NoteFolderNotFoundException::new);
        folder.rename(name);

        return save(folder);
    }

    /** The notes stay. They are in no folder after that. */
    @Transactional
    public void delete(UUID accountId, UUID folderId) {
        if (folders.deleteByIdAndAccountId(folderId, accountId) == 0) {
            throw new NoteFolderNotFoundException();
        }
    }

    private NoteFolderEntity save(NoteFolderEntity folder) {
        try {
            return folders.saveAndFlush(folder);
        } catch (DataIntegrityViolationException exception) {
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new NoteFolderNameTakenException() : exception;
        }
    }
}
