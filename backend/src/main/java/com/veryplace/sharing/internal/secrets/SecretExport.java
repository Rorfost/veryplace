package com.veryplace.sharing.internal.secrets;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPages;
import com.veryplace.export.ExportPart;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Only the label and the rules, because the browser of the user locked the secret itself. */
@Component
@RequiredArgsConstructor
class SecretExport implements ExportPart {

    private final SecretService secrets;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "secrets",
                ExportPages.read(
                        cursor -> secrets.findPage(accountId, cursor),
                        SecretsResponse::items,
                        SecretsResponse::nextCursor));
    }
}
