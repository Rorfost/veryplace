package com.veryplace.sharing.internal.access;

import java.security.SecureRandom;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** The random codes in public links, such as "k7m2xq9r". */
@Component
class ShareCodes {

    // Without 0, 1 and l, because they look like other characters. Without vowels, a code almost never spells a word.
    private static final String CHARACTERS = "23456789bcdfghjkmnpqrstvwxyz";

    private final SecureRandom random = new SecureRandom();

    String next(int length) {
        return random.ints(length, 0, CHARACTERS.length())
                .mapToObj(index -> String.valueOf(CHARACTERS.charAt(index)))
                .collect(Collectors.joining());
    }
}
