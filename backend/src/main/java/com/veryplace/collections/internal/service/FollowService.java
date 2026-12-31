package com.veryplace.collections.internal.service;

import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.internal.persistence.FollowerRepository;
import java.util.Base64;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Service;

/** People follow a collection, and then get an email when something is new. The owner sees only how many they are. */
@Service
@RequiredArgsConstructor
public class FollowService {

    private static final int KEY_BYTES = 24;
    private static final StringKeyGenerator KEYS =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), KEY_BYTES);

    private final FollowerRepository followers;

    /** Somebody who the owner removed cannot follow. For the owner, nothing happens, because the owner knows everything. */
    public void follow(OpenCollection me) {
        if (!me.canTakePart()) {
            throw new FollowNotPossibleException();
        }

        if (me.isOwner()) {
            return;
        }

        followers.add(me.id(), me.accountId(), me.linkId(), KEYS.generateKey());
    }

    /** Also for somebody who does not follow. */
    public void stop(UUID accountId, UUID collectionId) {
        followers.remove(collectionId, accountId);
    }

    /** From the email. A wrong key does nothing, so nobody can try keys. */
    public void stopWithKey(String stopKey) {
        followers.removeWithKey(stopKey);
    }
}
