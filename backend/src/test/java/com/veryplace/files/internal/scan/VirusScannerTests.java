package com.veryplace.files.internal.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.io.ByteArrayResource;

/** Talks to a small copy of ClamAV that understands the same command. */
@ExtendWith(OutputCaptureExtension.class)
class VirusScannerTests {

    private static final Duration LONGEST_WAIT = Duration.ofSeconds(1);
    private static final byte[] SMALL_FILE = "hello".getBytes(StandardCharsets.UTF_8);

    private ServerSocket clamAv;

    @BeforeEach
    void start() throws IOException {
        clamAv = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    }

    @AfterEach
    void stop() throws IOException {
        clamAv.close();
    }

    @Test
    void isOffWithoutAnAddress() {
        assertThat(new VirusScanner(new VirusScanProperties("", 3310)).isOn()).isFalse();
        assertThat(scanner().isOn()).isTrue();
    }

    /** One byte, exactly one part, and more than one part. */
    @ParameterizedTest
    @ValueSource(ints = {1, 64 * 1024, 200_000})
    void sendsTheWholeFile(int size) {
        byte[] file = new byte[size];
        new Random(7).nextBytes(file);
        var received = answerWith("stream: OK\0");

        assertThat(scanner().findsVirus(new ByteArrayResource(file))).isFalse();
        assertThat(received.join()).isEqualTo(file);
    }

    @Test
    void findsAVirus(CapturedOutput output) {
        answerWith("stream: Win.Test.EICAR_HDB-1 FOUND\0");

        assertThat(scanner().findsVirus(new ByteArrayResource(SMALL_FILE))).isTrue();
        assertThat(output).contains("Win.Test.EICAR_HDB-1");
    }

    /** Then nobody knows what the file is, so it must not look like a good one. */
    @ParameterizedTest
    @ValueSource(strings = {"INSTREAM size limit exceeded. ERROR\0", "UNKNOWN COMMAND\0", ""})
    void refusesEveryOtherAnswer(String answer) {
        answerWith(answer);

        assertRefused();
    }

    @Test
    void refusesWhenNobodyIsThere() throws IOException {
        clamAv.close();

        assertRefused();
    }

    @Test
    void refusesWhenTheAnswerTakesTooLong() {
        // Accepts the connection, but never reads it.
        assertRefused();
    }

    private VirusScanner scanner() {
        var settings = new VirusScanProperties(clamAv.getInetAddress().getHostAddress(), clamAv.getLocalPort());

        return new VirusScanner(settings, LONGEST_WAIT);
    }

    private void assertRefused() {
        assertThatThrownBy(() -> scanner().findsVirus(new ByteArrayResource(SMALL_FILE)))
                .isInstanceOf(VirusScannerException.class);
    }

    /** Returns the file that arrived. */
    private CompletableFuture<byte[]> answerWith(String answer) {
        return CompletableFuture.supplyAsync(() -> {
            try (Socket visitor = clamAv.accept()) {
                var input = new DataInputStream(visitor.getInputStream());
                assertThat(new String(input.readNBytes(10), StandardCharsets.US_ASCII))
                        .isEqualTo("zINSTREAM\0");

                var file = new ByteArrayOutputStream();

                for (int size = input.readInt(); size > 0; size = input.readInt()) {
                    file.write(input.readNBytes(size));
                }

                visitor.getOutputStream().write(answer.getBytes(StandardCharsets.US_ASCII));

                return file.toByteArray();
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        });
    }
}
