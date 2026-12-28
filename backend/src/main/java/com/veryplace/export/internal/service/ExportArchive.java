package com.veryplace.export.internal.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.veryplace.common.ApiException;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportName;
import java.io.BufferedWriter;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StreamUtils;
import tools.jackson.core.exc.JacksonIOException;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.SequenceWriter;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes a ZIP file straight to the user, so it is never on our disk or in our memory.
 *
 * <p>An {@link UncheckedIOException} always means that the user is gone. Problems with the storage never leave this
 * class.
 */
@Slf4j
class ExportArchive implements ExportFiles {

    private static final ObjectWriter JSON = JsonMapper.shared()
            .rebuild()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .changeDefaultPropertyInclusion(
                    _ -> JsonInclude.Value.construct(JsonInclude.Include.NON_NULL, JsonInclude.Include.USE_DEFAULTS))
            .build()
            .writer();

    /** After so many problems, the storage does not work. Waiting for each file would then take hours. */
    private static final int MOST_PROBLEMS = 5;

    private static final String NOT_THERE = "We could not read it. Download it on the website.";
    private static final String ONLY_A_PART = "Only a part of it is here. Download it on the website.";

    private final ZipOutputStream zip;
    private final SafeNames names = new SafeNames();
    private final List<String> missingFiles = new ArrayList<>();
    private int storageProblems;

    ExportArchive(OutputStream target) {
        zip = new ZipOutputStream(target, StandardCharsets.UTF_8);
        // Most files are small already, such as photos. More work would only make the download slower.
        zip.setLevel(Deflater.BEST_SPEED);
    }

    @Override
    public String addText(ExportName name, String text) {
        return addText(name, writer -> writer.write(text));
    }

    @Override
    public String addText(ExportName name, TextWriter text) {
        return add(name, entry -> {
            Writer writer = new BufferedWriter(new OutputStreamWriter(entry, StandardCharsets.UTF_8));

            text.writeTo(writer);
            writer.flush();
        });
    }

    @Override
    public String addJson(String name, Object content) {
        return add(jsonName(name), entry -> JSON.writeValue(entry, content));
    }

    @Override
    public String addJsonList(String name, Stream<?> items) {
        return add(jsonName(name), entry -> {
            try (SequenceWriter list = JSON.writeValuesAsArray(entry)) {
                items.forEachOrdered(list::write);
            }
        });
    }

    @Override
    public Optional<String> addFile(ExportName name, Supplier<InputStream> open) {
        if (storageProblems >= MOST_PROBLEMS) {
            return miss(name, NOT_THERE);
        }

        try (InputStream content = open.get()) {
            return addContent(name, content);
        } catch (ApiException exception) {
            return miss(name, exception.getBody().getDetail());
        } catch (UncheckedIOException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            return missAfterProblem(name, NOT_THERE, exception);
        }
    }

    /** Call it at the end. Without it, no program can open the ZIP file. */
    void finish() {
        if (!missingFiles.isEmpty()) {
            addText(new ExportName(List.of(), "files-not-included", ".txt"), String.join("\n", missingFiles) + "\n");
        }

        run(zip::finish);
    }

    /** Sends what we have already, so the browser starts the download at once. */
    void sendNow() {
        run(zip::flush);
    }

    private Optional<String> addContent(ExportName name, InputStream content) {
        var readable = new ReadableContent(content);
        String path = add(name, readable::transferTo);

        return readable.problem == null ? Optional.of(path) : missAfterProblem(name, ONLY_A_PART, readable.problem);
    }

    private Optional<String> missAfterProblem(ExportName name, String reason, Exception problem) {
        // Not an error for the user, because the rest of the export is fine.
        log.warn("A file is missing in an export", problem);
        storageProblems++;

        return miss(name, reason);
    }

    private Optional<String> miss(ExportName name, String reason) {
        missingFiles.add("%s/%s%s: %s".formatted(String.join("/", name.folders()), name.name(), name.ending(), reason));

        return Optional.empty();
    }

    private static ExportName jsonName(String name) {
        return new ExportName(List.of(), name, ".json");
    }

    private String add(ExportName name, Content content) {
        String path = names.choosePath(name);

        run(() -> {
            zip.putNextEntry(new ZipEntry(path));
            content.writeTo(StreamUtils.nonClosing(zip));
            zip.closeEntry();
        });

        return path;
    }

    private static void run(Work work) {
        try {
            work.run();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (JacksonIOException exception) {
            throw new UncheckedIOException(exception.getCause());
        }
    }

    /** Ends early when the storage breaks. Otherwise we could not see if the storage or the user is gone. */
    private static class ReadableContent extends FilterInputStream {

        private IOException problem;

        ReadableContent(InputStream content) {
            super(content);
        }

        @Override
        public int read(byte[] target, int start, int length) {
            try {
                return super.read(target, start, length);
            } catch (IOException exception) {
                problem = exception;

                return -1;
            }
        }
    }

    private interface Content {

        void writeTo(OutputStream entry) throws IOException;
    }

    private interface Work {

        void run() throws IOException;
    }
}
