package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.collections.CollectionName;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.tags.TagNames;
import com.veryplace.tags.UserTags;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * The bookmarks as a web page, in the old format that all browsers can import. Its strange HTML, such as the tags without
 * an end, is a part of the format.
 */
@Component
@RequiredArgsConstructor
class BookmarkExport implements ExportPart {

    private static final Limit AT_ONCE = Limit.of(200);

    private static final String START = """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
            <TITLE>Bookmarks</TITLE>
            <H1>Bookmarks</H1>
            <DL><p>
            """;

    private static final String END = "</DL><p>\n";

    private final BookmarkRepository bookmarks;
    private final ThingsInCollections collections;
    private final UserTags tags;

    /** Only folders exist in this format. So a bookmark is in the folder of its first collection, and nowhere twice. */
    @Override
    public void write(UUID accountId, ExportFiles files) {
        TagNames tagNames = tags.findNames(accountId);
        Map<UUID, List<CollectionName>> inCollections = collections.findCollections(accountId, ThingKind.BOOKMARK);

        Map<String, List<UUID>> folders = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        inCollections.forEach(
                (bookmarkId, names) -> folders.computeIfAbsent(names.getFirst().name(), name -> new ArrayList<>())
                        .add(bookmarkId));

        files.addText(new ExportName(List.of(), "bookmarks", ".html"), page -> {
            page.write(START);

            for (Map.Entry<String, List<UUID>> folder : folders.entrySet()) {
                page.write("<DT><H3>%s</H3>\n<DL><p>\n".formatted(html(folder.getKey())));
                write(bookmarks.findByAccountIdAndIdInOrderById(accountId, folder.getValue()).stream(), tagNames, page);
                page.write(END);
            }

            Stream<BookmarkEntity> others = ExportPages.read(
                            after -> bookmarks.findAfter(accountId, after, AT_ONCE), BookmarkEntity::getId)
                    .filter(bookmark -> !inCollections.containsKey(bookmark.getId()));
            write(others, tagNames, page);
            page.write(END);
        });
    }

    private static void write(Stream<BookmarkEntity> found, TagNames tagNames, Writer page) throws IOException {
        Iterator<BookmarkEntity> all = found.iterator();

        while (all.hasNext()) {
            BookmarkEntity bookmark = all.next();
            write(bookmark, tagNames.of(bookmark.getTagIds()), page);
        }
    }

    private static void write(BookmarkEntity bookmark, List<String> tags, Writer page) throws IOException {
        String title = bookmark.getTitle() == null ? bookmark.getUrl() : bookmark.getTitle();

        page.write("<DT><A HREF=\"%s\" ADD_DATE=\"%d\"%s>%s</A>\n"
                .formatted(
                        html(bookmark.getUrl()),
                        bookmark.getCreatedAt().getEpochSecond(),
                        tags.isEmpty() ? "" : " TAGS=\"%s\"".formatted(html(String.join(",", tags))),
                        html(title)));

        if (bookmark.getDescription() != null) {
            page.write("<DD>%s\n".formatted(html(bookmark.getDescription())));
        }
    }

    /** Text of a user must never become a part of the page itself. */
    private static String html(String text) {
        return HtmlUtils.htmlEscape(text, "UTF-8");
    }
}
