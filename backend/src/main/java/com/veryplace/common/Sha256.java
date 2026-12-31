package com.veryplace.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** A fast one-way hash. Never use it for passwords: they need the slow {@code PasswordEncoder}. */
public final class Sha256 {

    private Sha256() {}

    public static byte[] hash(String text) {
        return hash(text.getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] hash(byte[] content) {
        return create().digest(content);
    }

    /** Reads the content in small parts, so a large file does not fill our memory. */
    public static byte[] hash(InputStream content) throws IOException {
        DigestInputStream reader = new DigestInputStream(content, create());
        reader.transferTo(OutputStream.nullOutputStream());

        return reader.getMessageDigest().digest();
    }

    private static MessageDigest create() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
