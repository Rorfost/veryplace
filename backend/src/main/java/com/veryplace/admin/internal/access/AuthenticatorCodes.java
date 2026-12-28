package com.veryplace.admin.internal.access;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.stream.LongStream;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The 6-digit codes of an authenticator app, such as Google Authenticator. The app and the server calculate them from
 * the same key and the time (RFC 6238), so the app needs no internet.
 */
final class AuthenticatorCodes {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BITS_OF_A_LETTER = 5;

    private static final long SECONDS_OF_A_CODE = 30;

    /** All common apps use this method. It is old, but safe for this job. */
    private static final String METHOD = "HmacSHA1";

    private final byte[] key;

    /** @param key as text, with the letters A to Z and 2 to 7 */
    AuthenticatorCodes(String key) {
        this.key = decode(key);
    }

    /**
     * Also accepts the code before and the one after, because the clock of a phone can be a little wrong.
     *
     * @return the number of the code, so nobody can use it twice. Empty when the code is wrong
     */
    OptionalLong findNumber(String code, Instant now) {
        long current = now.getEpochSecond() / SECONDS_OF_A_CODE;

        return LongStream.rangeClosed(current - 1, current + 1)
                .filter(number -> isSame(codeAt(number), code))
                .findFirst();
    }

    private String codeAt(long number) {
        byte[] hash = hash(ByteBuffer.allocate(Long.BYTES).putLong(number).array());

        // The last 4 bits say where the 4 bytes of the code start.
        int start = hash[hash.length - 1] & 0xf;
        int value = ByteBuffer.wrap(hash).getInt(start) & Integer.MAX_VALUE;

        return "%06d".formatted(value % 1_000_000);
    }

    private byte[] hash(byte[] content) {
        try {
            Mac mac = Mac.getInstance(METHOD);
            mac.init(new SecretKeySpec(key, METHOD));

            return mac.doFinal(content);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Java cannot calculate a code", exception);
        }
    }

    /** Always takes the same time, so nobody can find the code digit by digit. */
    private static boolean isSame(String expected, String code) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), code.getBytes(StandardCharsets.UTF_8));
    }

    /** Every letter stands for 5 bits (Base32, RFC 4648). Java has no method for it. */
    private static byte[] decode(String text) {
        var bytes = new ByteArrayOutputStream();
        int waiting = 0;
        int waitingBits = 0;

        for (char letter : text.toCharArray()) {
            waiting = (waiting << BITS_OF_A_LETTER) | LETTERS.indexOf(letter);
            waitingBits += BITS_OF_A_LETTER;

            if (waitingBits >= Byte.SIZE) {
                waitingBits -= Byte.SIZE;
                bytes.write(waiting >> waitingBits);
            }
        }

        return bytes.toByteArray();
    }
}
