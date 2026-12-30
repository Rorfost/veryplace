package com.veryplace.sharing.internal.guests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.veryplace.sharing.internal.access.GuestItems;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.persistence.TextFormat;
import com.veryplace.sharing.internal.texts.TextService;
import org.junit.jupiter.api.Test;

class GuestServiceTests {

    private final GuestItems items = mock();
    private final LinkService links = mock();
    private final TextService texts = mock();

    @Test
    void nobodySharesWithoutAnAccountWhileItIsOff() {
        var guests = new GuestService(new GuestSharingProperties(false), items, links, texts, mock(), mock());
        var link = new CreateGuestLinkRequest("example.com", null, null, null, null);
        var text = new CreateGuestTextRequest(null, "Hello", TextFormat.PLAIN, null, null, null, null);

        assertThat(guests.isOn()).isFalse();
        assertThatThrownBy(() -> guests.createLink(link, "10.0.0.1")).isInstanceOf(GuestSharingOffException.class);
        assertThatThrownBy(() -> guests.createText(text, "10.0.0.1")).isInstanceOf(GuestSharingOffException.class);

        verifyNoInteractions(items, links, texts);
    }
}
