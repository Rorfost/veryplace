package com.veryplace.export;

import java.util.List;

/**
 * The name of a file in the export. It can come from the user, because the export makes it safe and never uses the same
 * one two times.
 *
 * @param folders from the outside to the inside
 * @param name without the ending. Empty when the user chose no title
 * @param ending such as ".md". Empty when it has none
 */
public record ExportName(List<String> folders, String name, String ending) {

    /** Longer ones are a part of the name, such as in "Notes. What we saw in Goa". */
    private static final int LONGEST_ENDING = 10;

    public static ExportName in(String folder, String name, String ending) {
        return new ExportName(List.of(folder), name, ending);
    }

    /** @param fileName with its ending, such as "tickets.pdf" */
    public static ExportName ofFile(String folder, String fileName) {
        int dot = fileName.lastIndexOf('.');

        return dot <= 0 || fileName.length() - dot > LONGEST_ENDING
                ? in(folder, fileName, "")
                : in(folder, fileName.substring(0, dot), fileName.substring(dot));
    }
}
