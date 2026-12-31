package com.veryplace.sharing.internal.links;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LinkExport implements ExportPart {

    private final LinkService links;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "links",
                ExportPages.read(
                        cursor -> links.findPage(accountId, null, null, null, cursor),
                        LinksResponse::items,
                        LinksResponse::nextCursor));
    }
}
