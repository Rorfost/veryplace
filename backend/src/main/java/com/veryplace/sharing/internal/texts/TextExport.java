package com.veryplace.sharing.internal.texts;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import com.veryplace.sharing.internal.persistence.TextFormat;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Each text is a file. One more file has their links and rules. */
@Component
@RequiredArgsConstructor
class TextExport implements ExportPart {

    private final TextService texts;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        List<ExportedText> written = ExportPages.read(
                        cursor -> texts.findPage(accountId, cursor), TextsResponse::items, TextsResponse::nextCursor)
                .flatMap(preview -> find(accountId, preview.id()))
                .map(text -> ExportedText.from(
                        text, files.addText(ExportName.in("texts", text.title(), ".txt"), text.content())))
                .toList();

        files.addJsonList("texts", written.stream());
    }

    /** Empty when the user deleted the text a moment ago. */
    private Stream<TextResponse> find(UUID accountId, UUID textId) {
        try {
            return Stream.of(texts.find(accountId, textId));
        } catch (SharedItemNotFoundException exception) {
            return Stream.empty();
        }
    }

    /** @param path where the text is in the export */
    private record ExportedText(
            String path,
            String title,
            TextFormat format,
            String url,
            SharedItemStatus status,
            Instant expiresAt,
            boolean hasPassword,
            Integer maxOpens,
            long openCount,
            Instant createdAt) {

        static ExportedText from(TextResponse text, String path) {
            return new ExportedText(
                    path,
                    text.title(),
                    text.format(),
                    text.url(),
                    text.status(),
                    text.expiresAt(),
                    text.hasPassword(),
                    text.maxOpens(),
                    text.openCount(),
                    text.createdAt());
        }
    }
}
