package com.veryplace.search;

import com.veryplace.common.UserInput;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** The words that a user looks for. An item must have all of them, and the beginning of a word is enough. */
public record SearchWords(List<String> words) {

    /** The database leaves them out of the items too. Without them, no word can change our query. */
    private static final String SIGNS = "[\\p{P}\\p{S}]";

    public static SearchWords of(String typed) {
        String clean = UserInput.removeBrokenCharacters(typed).replaceAll(SIGNS, " ");

        return new SearchWords(Arrays.stream(clean.split("\\s+"))
                .filter(word -> !word.isEmpty())
                .toList());
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    /** Such as {@code 'goa':* & 'trip':*}, for {@code to_tsquery}. */
    public String toQuery() {
        return join("'%s':*");
    }

    /** Finds the words only in the name of an item, such as the title of a note. */
    public String toNameQuery() {
        return join("'%s':*A");
    }

    /** Finds the first place in the text with one of the words. */
    public String toPattern() {
        return "\\m(" + String.join("|", words) + ")";
    }

    private String join(String format) {
        return words.stream().map(format::formatted).collect(Collectors.joining(" & "));
    }

    /** Leaves out the words, because this could appear in the logs. */
    @Override
    public String toString() {
        return "SearchWords[hidden]";
    }
}
