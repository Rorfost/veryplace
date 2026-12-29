package com.veryplace.account.internal.username;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Makes usernames from the name of a user, such as "rajpatel" for "Raj Patel".
 *
 * <p>Never use the email for this. Everyone can see a username, but an email is private.
 */
final class UsernameSuggestions {

    private static final int MIN_LENGTH = 3;
    private static final int MAX_LENGTH = 30;

    private static final String GENERAL_NAME = "user";

    private UsernameSuggestions() {}

    /** The best one comes first. The last ones have long numbers, so one of them is nearly always free. */
    static List<String> from(String name) {
        String start = lettersAndNumbers(name);

        // For example a name in Hindi, or "Admin".
        if (start.isEmpty() || ReservedUsernames.looksLikeVeryPlace(start)) {
            return withNumbers(GENERAL_NAME, 4, 5, 6, 8).toList();
        }

        boolean needsNumber = start.length() < MIN_LENGTH || ReservedUsernames.contains(start);
        Stream<String> withoutNumber = needsNumber ? Stream.empty() : Stream.of(shorten(start, MAX_LENGTH));

        return Stream.concat(withoutNumber, withNumbers(start, 2, 2, 3, 4, 6, 8))
                .toList();
    }

    private static String lettersAndNumbers(String name) {
        // Splits "é" into "e" and its accent, so the letter stays.
        return Normalizer.normalize(name, Normalizer.Form.NFKD)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "")
                .replaceFirst("^[0-9]+", "");
    }

    /** One username for each number of digits. */
    private static Stream<String> withNumbers(String start, int... digits) {
        return IntStream.of(digits).mapToObj(count -> shorten(start, MAX_LENGTH - count) + randomNumber(count));
    }

    private static int randomNumber(int digits) {
        int first = (int) Math.pow(10, digits - 1);

        return ThreadLocalRandom.current().nextInt(first, first * 10);
    }

    private static String shorten(String text, int maxLength) {
        return text.substring(0, Math.min(text.length(), maxLength));
    }
}
