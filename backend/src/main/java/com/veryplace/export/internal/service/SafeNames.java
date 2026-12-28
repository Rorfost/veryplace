package com.veryplace.export.internal.service;

import com.veryplace.common.UserInput;
import com.veryplace.export.ExportName;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Turns titles into paths that work on Windows, macOS and Linux. Remembers them, so no file replaces another one. */
class SafeNames {

    private static final String NO_NAME = "Untitled";

    /** Counts an emoji as one. Windows cannot open a path with more than 260 characters. */
    private static final int MAX_LENGTH = 80;

    /** Not possible in a name on Windows. A slash would also make a new folder. */
    private static final String FORBIDDEN = "[\\\\/:*?\"<>|]";

    /** They turn the text around, so a program could look like "invoice-exe.pdf". */
    private static final String TURN_AROUND = "[\\u202A-\\u202E\\u2066-\\u2069]";

    /** Windows removes them without a word. */
    private static final String DOTS_AND_SPACES_AT_THE_END = "[. ]+$";

    /** Windows keeps these names for itself, also with an ending. */
    private static final Pattern RESERVED =
            Pattern.compile("(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?", Pattern.CASE_INSENSITIVE);

    /** In small letters, because "Goa.md" and "goa.md" are the same file on Windows and macOS. */
    private final Set<String> usedFiles = new HashSet<>();

    private final Set<String> usedFolders = new HashSet<>();

    String choosePath(ExportName wanted) {
        String folder = "";

        for (String name : wanted.folders()) {
            folder = chooseFolder(folder + clean(name)) + "/";
        }

        String start = folder + clean(wanted.name());
        String ending = wanted.ending().replaceAll(FORBIDDEN + "|\\s", "-");
        String path = start + ending;

        for (int number = 2; !isFree(path); number++) {
            path = "%s (%d)%s".formatted(start, number, ending);
        }

        usedFiles.add(small(path));

        return path;
    }

    private String chooseFolder(String wanted) {
        String folder = wanted;

        for (int number = 2; usedFiles.contains(small(folder)); number++) {
            folder = "%s (%d)".formatted(wanted, number);
        }

        usedFolders.add(small(folder));

        return folder;
    }

    private boolean isFree(String path) {
        return !usedFiles.contains(small(path)) && !usedFolders.contains(small(path));
    }

    private static String clean(String name) {
        String line = UserInput.onOneLine(name);

        if (line == null) {
            return NO_NAME;
        }

        String safe = shorten(line.replaceAll(TURN_AROUND, "").replaceAll(FORBIDDEN, "-"))
                .replaceAll(DOTS_AND_SPACES_AT_THE_END, "");

        if (safe.isEmpty()) {
            return NO_NAME;
        }

        return RESERVED.matcher(safe).matches() ? "_" + safe : safe;
    }

    private static String shorten(String name) {
        return name.codePointCount(0, name.length()) <= MAX_LENGTH
                ? name
                : name.substring(0, name.offsetByCodePoints(0, MAX_LENGTH));
    }

    private static String small(String path) {
        return path.toLowerCase(Locale.ROOT);
    }
}
