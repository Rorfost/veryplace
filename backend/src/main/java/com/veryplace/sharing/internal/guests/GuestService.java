package com.veryplace.sharing.internal.guests;

import com.veryplace.common.FrontendProperties;
import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import com.veryplace.sharing.internal.access.GuestItem;
import com.veryplace.sharing.internal.access.GuestItems;
import com.veryplace.sharing.internal.links.LinkService;
import com.veryplace.sharing.internal.texts.TextService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sharing without an account. */
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(GuestSharingProperties.class)
class GuestService {

    private final GuestSharingProperties settings;
    private final GuestItems items;
    private final LinkService links;
    private final TextService texts;
    private final FrontendProperties frontend;
    private final AppSwitches switches;

    boolean isOn() {
        return settings.enabled() && switches.isOn(AppSwitch.GUEST_SHARING);
    }

    /** @param network where the guest is, for the limits */
    GuestItemResponse createLink(CreateGuestLinkRequest request, String network) {
        checkIfAllowed(network);

        return toResponse(links.createForGuest(request.targetUrl(), request.name()));
    }

    GuestItemResponse createText(CreateGuestTextRequest request, String network) {
        checkIfAllowed(network);

        return toResponse(texts.createForGuest(request.title(), request.content(), request.format(), request.name()));
    }

    void delete(UUID itemId, String key) {
        items.delete(itemId, key);
    }

    /** Items that do not exist any more are only left out, so one old item does not stop the others. */
    @Transactional
    KeptGuestItemsResponse keep(UUID accountId, KeepGuestItemsRequest request) {
        List<UUID> keptIds = request.items().stream()
                .filter(item -> items.moveToAccount(accountId, item.id(), item.key()))
                .map(KeepGuestItemsRequest.Item::id)
                .toList();

        return new KeptGuestItemsResponse(keptIds);
    }

    private void checkIfAllowed(String network) {
        if (!isOn()) {
            throw new GuestSharingOffException();
        }

        items.checkLimits(network);
    }

    private GuestItemResponse toResponse(GuestItem item) {
        return GuestItemResponse.from(item, frontend.addressOf(item.path()));
    }
}
