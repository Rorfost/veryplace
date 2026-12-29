package com.veryplace.sharing.internal.contents;

import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.SharedContent;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultSharedContents implements SharedContents {

    private static final int TEXT_LENGTH = 200;

    /** The name and the text of each kind in SQL, as in the search. */
    private static final Map<SharedItemKind, String> CONTENTS =
            Map.of(SharedItemKind.LINK, """
            SELECT id, account_id,
                COALESCE(name, guest_name, regexp_replace(target_url, '^https?://(www[.])?|/$', '', 'g')) AS name,
                CASE WHEN COALESCE(name, guest_name) IS NOT NULL THEN target_url END AS text
            FROM shared_items JOIN short_links ON shared_item_id = id
            """, SharedItemKind.TEXT, """
            SELECT id, account_id,
                COALESCE(title, NULLIF(btrim(regexp_replace(left(content, 100), '[[:space:]]+', ' ', 'g')), '')) AS name,
                CASE WHEN title IS NOT NULL THEN left(content, %d) END AS text
            FROM shared_items JOIN shared_texts ON shared_item_id = id
            """.formatted(TEXT_LENGTH));

    private final JdbcClient jdbc;
    private final SharingService sharing;
    private final FrontendProperties frontend;

    @Override
    @Transactional(readOnly = true)
    public List<SharedContent> find(UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds) {
        Map<UUID, SharedItem> items = sharing.findAll(ownerId, itemIds).stream()
                .collect(Collectors.toMap(SharedItem::id, Function.identity()));

        return start("id, name, text", ownerId, kind, itemIds).query(NameAndText.class).stream()
                .filter(content -> items.containsKey(content.id()))
                .map(content -> describe(items.get(content.id()), content))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findExisting(UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds) {
        return start("id", ownerId, kind, itemIds).query(UUID.class).set();
    }

    private JdbcClient.StatementSpec start(
            String columns, UUID ownerId, SharedItemKind kind, Collection<UUID> itemIds) {

        return jdbc.sql("SELECT %s FROM (%s) AS contents WHERE account_id = :ownerId AND id = ANY(:ids)"
                        .formatted(columns, CONTENTS.get(kind)))
                .param("ownerId", ownerId)
                .param("ids", new SqlArrayValue("uuid", itemIds.toArray()));
    }

    private SharedContent describe(SharedItem item, NameAndText content) {
        return new SharedContent(item, frontend.addressOf(item.path()), content.name(), content.text());
    }

    private record NameAndText(UUID id, String name, String text) {}
}
