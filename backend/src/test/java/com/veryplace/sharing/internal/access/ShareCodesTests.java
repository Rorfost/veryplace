package com.veryplace.sharing.internal.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ShareCodesTests {

    private final SharedItemRepository items = mock();
    private final ShareCodes codes = new ShareCodes(items);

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

    // Two random codes are almost never the same, so no other test sees this.
    @Test
    void takesAnotherCodeWhenTheFirstOnesAreUsed() {
        when(items.existsByCode(anyString())).thenReturn(true, true, false);

        assertThat(codes.findFree(SharedItemKind.LINK)).hasSize(8);
        verify(items, times(3)).existsByCode(anyString());
    }

    @Test
    void givesUpWhenEveryCodeIsUsed() {
        when(items.existsByCode(anyString())).thenReturn(true);

        assertThatIllegalStateException().isThrownBy(() -> codes.findFree(SharedItemKind.LINK));
    }

    @Test
    void knowsWhatCouldBeACode() {
        assertThat(codes.next(8)).matches(ShareCodes::looksLikeCode);
        assertThat(codes.next(22)).matches(ShareCodes::looksLikeCode);
        assertThat(List.of("bcdfghj", "my-trips", "birthday")).noneMatch(ShareCodes::looksLikeCode);
    }

    @Test
    void isNewEachTime() {
        assertThat(Stream.generate(() -> codes.next(8)).limit(2_000)).doesNotHaveDuplicates();
    }
}
