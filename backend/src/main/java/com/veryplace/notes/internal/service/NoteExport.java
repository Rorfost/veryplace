package com.veryplace.notes.internal.service;

import com.veryplace.collections.CollectionName;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import com.veryplace.common.UserInput;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.files.PictureNotFoundException;
import com.veryplace.notes.internal.format.NoteMarkdown;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.notes.internal.persistence.NoteVersion;
import com.veryplace.notes.internal.persistence.NoteVersionRepository;
import com.veryplace.notes.internal.persistence.OldNoteText;
import com.veryplace.sharing.ShareLink;
import com.veryplace.tags.TagNames;
import com.veryplace.tags.UserTags;
import java.io.ByteArrayInputStream;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Each note is a Markdown file. The lines at its top have what does not fit into the text, such as the tags. */
@Component
@RequiredArgsConstructor
class NoteExport implements ExportPart {

    /** A note can be long, so only a few are in our memory at the same moment. */
    private static final Limit AT_ONCE = Limit.of(50);

    /** The folder next to the notes. */
    private static final String PICTURES = "pictures";

    private static final DateTimeFormatter VERSION_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm").withZone(ZoneOffset.UTC);

    private final NoteRepository notes;
    private final ThingsInCollections collections;
    private final UserTags tags;
    private final NoteShareService shares;
    private final NoteVersionRepository versions;
    private final StoredNotePictures pictures;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        TagNames tagNames = tags.findNames(accountId);
        Map<UUID, List<CollectionName>> inCollections = collections.findCollections(accountId, ThingKind.NOTE);

        ExportPages.read(after -> notes.findAfter(accountId, after, AT_ONCE), NoteEntity::getId)
                .peek(note -> writePictures(note, files))
                .forEach(note -> write(
                        note,
                        inCollections.getOrDefault(note.getId(), List.of()).stream()
                                .map(CollectionName::name)
                                .toList(),
                        tagNames.of(note.getTagIds()),
                        shares.findLink(accountId, note.getId()).orElse(null),
                        files));

        ExportPages.read(
                        after -> versions.findAfter(accountId, after, AT_ONCE.max()),
                        (OldNoteText old) -> old.version().id())
                .forEach(old -> write(old, files));
    }

    /** The text of the note says where each one is, so the name is its ID. */
    private void writePictures(NoteEntity note, ExportFiles files) {
        for (UUID pictureId : pictures.findIn(note.getId())) {
            files.addFile(
                    new ExportName(List.of("notes", PICTURES), pictureId.toString(), ".jpg"),
                    () -> new ByteArrayInputStream(pictures.openForExport(note.getAccountId(), pictureId)
                            .orElseThrow(PictureNotFoundException::new)));
        }
    }

    /** The time is in the name, because a note can have many old versions. */
    private static void write(OldNoteText old, ExportFiles files) {
        NoteVersion version = old.version();
        String name =
                "%s %s".formatted(nameOf(version.title(), version.text()), VERSION_TIME.format(version.writtenAt()));

        files.addText(
                new ExportName(List.of("notes", "old versions"), name, ".md"),
                NoteMarkdown.from(old.content().json(), "../" + PICTURES + "/"));
    }

    private static String nameOf(String title, String text) {
        return title == null ? firstLineOf(text) : title;
    }

    private static void write(
            NoteEntity note, List<String> collections, List<String> tags, ShareLink link, ExportFiles files) {
        String name = nameOf(note.getTitle(), note.getText());

        files.addText(ExportName.in("notes", name, ".md"), """
                ---
                %s
                ---

                %s
                """.formatted(
                        String.join("\n", describe(note, collections, tags, link)),
                        NoteMarkdown.from(note.getContent(), PICTURES + "/")));
    }

    private static List<String> describe(NoteEntity note, List<String> collections, List<String> tags, ShareLink link) {
        List<String> lines = new ArrayList<>();

        if (note.getTitle() != null) {
            lines.add("title: " + quoted(note.getTitle()));
        }

        if (!collections.isEmpty()) {
            lines.add("collections: " + quoted(collections));
        }

        if (!tags.isEmpty()) {
            lines.add("tags: " + quoted(tags));
        }

        if (note.isPinned()) {
            lines.add("pinned: true");
        }

        if (link != null) {
            lines.add("link: " + quoted(link.url()));
        }

        lines.add("created: " + note.getCreatedAt());
        lines.add("changed: " + note.getChangedAt());

        return lines;
    }

    /** These lines are YAML, and YAML can read JSON. So a title with a quote or a colon does no harm. */
    private static String quoted(Object value) {
        return JsonMapper.shared().writeValueAsString(value);
    }

    private static String firstLineOf(String text) {
        return UserInput.onOneLine(text.lines().findFirst().orElse(null));
    }
}
