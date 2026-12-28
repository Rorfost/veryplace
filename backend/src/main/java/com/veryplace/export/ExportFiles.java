package com.veryplace.export;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** The files in the export of one user. Write one after the other. Each method returns the path in the ZIP file. */
public interface ExportFiles {

    String addText(ExportName name, String text);

    /** For a long text that should never be in our memory as a whole. */
    String addText(ExportName name, TextWriter text);

    /** One thing as JSON. Fields without a value are left out. */
    String addJson(String name, Object content);

    /** A list of things as JSON. It takes them one by one, so the list can be long. */
    String addJsonList(String name, Stream<?> items);

    /**
     * A file from the storage. A problem with one file does not stop the export: the file is then in a list of missing
     * files, together with the reason.
     *
     * @param open runs right before we need the content. We close it
     * @return empty when the file is missing
     */
    Optional<String> addFile(ExportName name, Supplier<InputStream> open);

    @FunctionalInterface
    interface TextWriter {

        void writeTo(Writer writer) throws IOException;
    }
}
