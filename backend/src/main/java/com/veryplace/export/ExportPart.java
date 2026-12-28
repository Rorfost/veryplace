package com.veryplace.export;

import java.util.UUID;

/**
 * One part of the export, such as all notes. Every module with private data has one.
 *
 * <p>It leaves out the trash, and it says with real words what we cannot give, such as the text of a secret.
 */
public interface ExportPart {

    /**
     * Writes the files while the user downloads them, which can take minutes. So read the items in small steps with
     * {@link ExportPages}, and never keep a transaction open.
     */
    void write(UUID accountId, ExportFiles files);
}
