package com.veryplace.sharing.internal.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ShareCodesTests {

    private final ShareCodes codes = new ShareCodes();

    @Test
    void hasTheLengthThatWeAskFor() {
        assertThat(codes.next(8)).hasSize(8);
        assertThat(codes.next(20)).hasSize(20);
    }

    // People read a code aloud or type it from paper. Without vowels, it almost never spells a word.
    @Test
    void usesEveryLetterAndNumberExceptVowelsAndTheOnesThatLookAlike() {
        var used = Stream.generate(() -> codes.next(8))
                .limit(2_000)
                .flatMap(code -> code.chars().mapToObj(Character::toString))
                .collect(Collectors.toSet());

        var all = IntStream.concat(IntStream.rangeClosed('0', '9'), IntStream.rangeClosed('a', 'z'))
                .mapToObj(Character::toString)
                .filter(character -> !"aeiou01l".contains(character))
                .toList();

        assertThat(used).containsExactlyInAnyOrderElementsOf(all);
    }

    @Test
    void isNewEachTime() {
        assertThat(Stream.generate(() -> codes.next(8)).limit(2_000)).doesNotHaveDuplicates();
    }
}
