package com.veryplace.profiles.internal.web;

import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.PrivateItem;
import com.veryplace.profiles.internal.service.ThingsOnProfile;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A collection with a public link, on the profile of its owner. */
@TestComponent
public class ProfileThingItem implements PrivateItem {

    private final ThingsOnProfile things;
    private final SharingService sharing;
    private final JdbcClient jdbc;

    ProfileThingItem(ThingsOnProfile things, SharingService sharing, JdbcClient jdbc) {
        this.things = things;
        this.sharing = sharing;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/my-profile/things/{kind}/{thingId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID collectionId = TestCollections.insert(jdbc, ownerId);
        sharing.share(ownerId, SharedItemKind.COLLECTION, collectionId, null, new AccessRules(null, null, null));
        things.add(ownerId, SharedItemKind.COLLECTION, collectionId);

        return "/api/v1/my-profile/things/COLLECTION/" + collectionId;
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("SELECT CAST(count(*) AS TEXT) FROM profile_things WHERE thing_id = ?")
                .param(UUID.fromString(address.substring(address.lastIndexOf('/') + 1)))
                .query(String.class)
                .optional();
    }
}
