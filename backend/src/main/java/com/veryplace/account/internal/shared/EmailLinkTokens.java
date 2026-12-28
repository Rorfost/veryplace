package com.veryplace.account.internal.shared;

import com.veryplace.common.Sha256;
import java.util.Base64;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;

/** The secret codes in the links that we send by email. The database gets only their hash. */
public final class EmailLinkTokens {

    private static final int BYTES = 32;

    private static final StringKeyGenerator GENERATOR =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), BYTES);

    private EmailLinkTokens() {}

    public static String create() {
        return GENERATOR.generateKey();
    }

    /** A fast hash is enough here, because nobody can guess 32 random bytes. */
    public static byte[] hash(String token) {
        return Sha256.hash(token);
    }
}
