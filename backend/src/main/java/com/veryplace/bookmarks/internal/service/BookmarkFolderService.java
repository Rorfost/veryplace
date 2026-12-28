package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkFolder;
import com.veryplace.bookmarks.internal.persistence.BookmarkFolderEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkFolderList;
import com.veryplace.bookmarks.internal.persistence.BookmarkFolderRepository;
import com.veryplace.common.BrokenRule;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The folders for the bookmarks of a user. */
@Service
@RequiredArgsConstructor
public class BookmarkFolderService {

    /** The website shows all folders at once. */
    public static final int MAX_FOLDERS = 200;

    private static final String UNIQUE_NAME = "bookmark_folders_name_unique";

    private final BookmarkFolderRepository folders;
    private final BookmarkFolderList list;

    @Transactional(readOnly = true)
    public List<BookmarkFolder> findAll(UUID accountId) {
        return list.find(accountId);
    }

    @Transactional
    public BookmarkFolderEntity create(UUID accountId, String name) {
        if (folders.countByAccountId(accountId) >= MAX_FOLDERS) {
            throw new TooManyBookmarkFoldersException();
        }

        return save(new BookmarkFolderEntity(accountId, name));
    }

    @Transactional
    public BookmarkFolderEntity rename(UUID accountId, UUID folderId, String name) {
        BookmarkFolderEntity folder =
                folders.findByIdAndAccountId(folderId, accountId).orElseThrow(BookmarkFolderNotFoundException::new);
        folder.rename(name);

        return save(folder);
    }

    /** The bookmarks stay. They are in no folder after that. */
    @Transactional
    public void delete(UUID accountId, UUID folderId) {
        if (folders.deleteByIdAndAccountId(folderId, accountId) == 0) {
            throw new BookmarkFolderNotFoundException();
        }
    }

    private BookmarkFolderEntity save(BookmarkFolderEntity folder) {
        try {
            return folders.saveAndFlush(folder);
        } catch (DataIntegrityViolationException exception) {
            throw BrokenRule.is(UNIQUE_NAME, exception) ? new BookmarkFolderNameTakenException() : exception;
        }
    }
}
