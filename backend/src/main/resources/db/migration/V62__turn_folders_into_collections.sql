-- Folders of notes and of bookmarks become collections, so there is only one way to put things together.
-- The old tables and columns stay for one more version. So the version before still works with them.

-- Where each old folder is now, for addresses that people saved. Also for folders that became one collection.
CREATE TABLE collections_from_folders (
    folder_id     UUID PRIMARY KEY,
    collection_id UUID NOT NULL REFERENCES collections (id) ON DELETE CASCADE
);

CREATE INDEX collections_from_folders_collection_idx ON collections_from_folders (collection_id);

-- Folders with the same name become one collection, also with other capital letters. The first name stays.
-- Everybody keeps all folders, even when that is more than the limit for new collections.
INSERT INTO collections (id, account_id, name, created_at, changed_at)
SELECT f.id, f.account_id, f.name, f.created_at, GREATEST(f.created_at, max(n.changed_at))
FROM note_folders f LEFT JOIN notes n ON n.folder_id = f.id AND n.deleted_at IS NULL
GROUP BY f.id
ON CONFLICT (account_id, lower(name)) WHERE deleted_at IS NULL
DO UPDATE SET changed_at = GREATEST(collections.changed_at, excluded.changed_at);

INSERT INTO collections (id, account_id, name, created_at, changed_at)
SELECT f.id, f.account_id, f.name, f.created_at, GREATEST(f.created_at, max(b.created_at))
FROM bookmark_folders f LEFT JOIN bookmarks b ON b.folder_id = f.id AND b.deleted_at IS NULL
GROUP BY f.id
ON CONFLICT (account_id, lower(name)) WHERE deleted_at IS NULL
DO UPDATE SET changed_at = GREATEST(collections.changed_at, excluded.changed_at);

INSERT INTO collections_from_folders (folder_id, collection_id)
SELECT f.id, c.id
FROM (SELECT id, account_id, name FROM note_folders UNION ALL SELECT id, account_id, name FROM bookmark_folders) f
JOIN collections c ON c.account_id = f.account_id AND lower(c.name) = lower(f.name) AND c.deleted_at IS NULL;

-- First the notes and then the bookmarks, both in the order of their old list. Things in the trash keep their place too.
INSERT INTO collection_things (collection_id, kind, thing_id, position)
SELECT f.collection_id, t.kind, t.id,
    (SELECT COALESCE(max(position), 0) FROM collection_things WHERE collection_id = f.collection_id)
        + row_number() OVER (PARTITION BY f.collection_id ORDER BY t.kind DESC, t.pinned DESC, t.sorted_at DESC, t.id DESC)
FROM (
    SELECT 'NOTE' AS kind, id, folder_id, pinned, changed_at AS sorted_at FROM notes
    UNION ALL
    SELECT 'BOOKMARK', id, folder_id, false, created_at FROM bookmarks
) t
JOIN collections_from_folders f ON f.folder_id = t.folder_id
ON CONFLICT (collection_id, kind, thing_id) DO NOTHING;
