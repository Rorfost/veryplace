package com.veryplace.sharing.internal.access;

import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.security.SecureRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The random codes in public links, such as "k7m2xq9r". */
@Component
@RequiredArgsConstructor
class ShareCodes {

    // Without 0, 1 and l, because they look like other characters. Without vowels, a code almost never spells a word.
    private static final String CHARACTERS = "23456789bcdfghjkmnpqrstvwxyz";

    /** Every code has at least 8 characters. The database has the same rule. */
    private static final Pattern FORMAT = Pattern.compile("[" + CHARACTERS + "]{8,}");

    private static final int MAX_TRIES = 10;

    private final SecureRandom random = new SecureRandom();
    private final SharedItemRepository items;

    /** Two items can still get the same code at the same moment. Then the database refuses the second one. */
    String findFree(SharedItemKind kind) {
        return Stream.generate(() -> next(kind.getCodeLength()))
                .limit(MAX_TRIES)
                .filter(code -> !items.existsByCode(code))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Found no free code for a new " + kind));
    }

    /** The name of a guest has the same address as a code. So such a name could take the place of a code. */
    static boolean looksLikeCode(String name) {
        return FORMAT.matcher(name).matches();
    }

    String next(int length) {
        return random.ints(length, 0, CHARACTERS.length())
                .mapToObj(index -> String.valueOf(CHARACTERS.charAt(index)))
                .collect(Collectors.joining());
    }
}
