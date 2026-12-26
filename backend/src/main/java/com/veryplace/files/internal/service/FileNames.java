package com.veryplace.files.internal.service;

import com.veryplace.common.UserInput;

/** The name that people see. We never use it as a path on a disk or in the storage. */
public final class FileNames {

    /** Counts an emoji as one, like the database. */
    public static final int MAX_LENGTH = 255;

    private static final String NO_NAME = "file";

    /** They turn the text around, so a program could look like "invoice-exe.pdf". Normal names never need them. */
    private static final String TURN_AROUND = "[\\u202A-\\u202E\\u2066-\\u2069]";

    private FileNames() {}

    /** Returns {@code null} when nothing is left. */
    public static String clean(String name) {
        return name == null ? null : UserInput.onOneLine(name.replaceAll(TURN_AROUND, ""));
    }

    /** A file always gets a name, because nobody can type one during an upload. */
    static String ofUpload(String sentName) {
        String name = clean(withoutFolders(sentName));

        if (name == null) {
            return NO_NAME;
        }

        return name.codePointCount(0, name.length()) <= MAX_LENGTH
                ? name
                : name.substring(0, name.offsetByCodePoints(0, MAX_LENGTH));
    }

    /** Some programs send the whole path, such as "C:\photos\goa.jpg". */
    private static String withoutFolders(String sentName) {
        return sentName == null ? null : sentName.replaceAll("^.*[/\\\\]", "");
    }
}
