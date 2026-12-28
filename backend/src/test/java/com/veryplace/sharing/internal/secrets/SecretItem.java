package com.veryplace.sharing.internal.secrets;

import com.veryplace.ownership.PrivateItem;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

/** A shared secret that nobody opened. */
@TestComponent
public class SecretItem implements PrivateItem {

    private final SecretService secrets;

    SecretItem(SecretService secrets) {
        this.secrets = secrets;
    }

    @Override
    public String address() {
        return "/api/v1/secrets/{secretId}";
    }

    @Override
    public String create(UUID ownerId) {
        var request = new CreateSecretRequest("Wi-Fi", "x".repeat(60), null, null);

        return "/api/v1/secrets/" + secrets.create(ownerId, request).id();
    }
}
