package com.veryplace.sharing.internal.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.internal.persistence.SharedItemRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Only for codes that are already used, because two random codes are almost never the same. */
class DefaultSharingServiceTests {

    private final SharedItemRepository items = mock();
    private final ShareCodes codes = mock();
    private final DefaultSharingService sharing =
            new DefaultSharingService(items, codes, null, null, mock(), null, null);

    @BeforeEach
    void useOneCode() {
        when(items.existsByCode("taken222")).thenReturn(true);
        when(items.saveAndFlush(any())).then(returnsFirstArg());
    }

    @Test
    void takesAnotherCodeWhenTheFirstOneIsUsed() {
        when(codes.next(anyInt())).thenReturn("taken222", "free2222");

        assertThat(share().path()).isEqualTo("/s/free2222");
    }

    @Test
    void givesUpWhenEveryCodeIsUsed() {
        when(codes.next(anyInt())).thenReturn("taken222");

        assertThatIllegalStateException().isThrownBy(this::share);
        verify(items, never()).saveAndFlush(any());
    }

    private SharedItem share() {
        return sharing.share(UUID.randomUUID(), SharedItemKind.LINK, null, new AccessRules(null, null, null));
    }
}
