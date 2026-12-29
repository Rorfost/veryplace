package com.veryplace.notes.internal.service;

import com.veryplace.common.UserInput;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.notes.internal.format.NoteMarkdown;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.notes.internal.persistence.NoteFolderEntity;
import com.veryplace.notes.internal.persistence.NoteFolderRepository;
import com.veryplace.notes.internal.persistence.NoteRepository;
import com.veryplace.sharing.ShareLink;
import com.veryplace.tags.TagNames;
import com.veryplace.tags.UserTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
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

    private final NoteRepository notes;
    private final NoteFolderRepository folders;
    private final UserTags tags;
    private final NoteShareService shares;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        TagNames tagNames = tags.findNames(accountId);
        Map<UUID, String> folderNames = folders.findAllOf(accountId).stream()
                .collect(Collectors.toMap(NoteFolderEntity::getId, NoteFolderEntity::getName));

        ExportPages.read(after -> notes.findAfter(accountId, after, AT_ONCE), NoteEntity::getId)
                .forEach(note -> write(
                        note,
                        note.getFolderId() == null ? null : folderNames.get(note.getFolderId()),
                        tagNames.of(note.getTagIds()),
                        shares.findLink(accountId, note.getId()).orElse(null),
                        files));
    }

    private static void write(NoteEntity note, String folder, List<String> tags, ShareLink link, ExportFiles files) {
        List<String> path = folder == null ? List.of("notes") : List.of("notes", folder);
        String name = note.getTitle() == null ? firstLineOf(note.getText()) : note.getTitle();

        files.addText(new ExportName(path, name, ".md"), """
                ---
                %s
                ---

                %s
                """.formatted(
                        String.join("\n", describe(note, folder, tags, link)), NoteMarkdown.from(note.getContent())));
    }

    private static List<String> describe(NoteEntity note, String folder, List<String> tags, ShareLink link) {
        List<String> lines = new ArrayList<>();

        if (note.getTitle() != null) {
            lines.add("title: " + quoted(note.getTitle()));
        }

        if (folder != null) {
            lines.add("folder: " + quoted(folder));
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
