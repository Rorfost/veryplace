package com.veryplace.files.internal.scan;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;

/**
 * Asks ClamAV if a file is a known virus. It is off without an address.
 *
 * <p>This is the only class that talks to ClamAV, so another scanner could take its place.
 */
@Slf4j
@Component
@EnableConfigurationProperties(VirusScanProperties.class)
public class VirusScanner {

    /** The "z" says that a zero ends the command. ClamAV then ends its answer with a zero too. */
    private static final byte[] START = "zINSTREAM\0".getBytes(StandardCharsets.US_ASCII);

    private static final int PART_SIZE = 64 * 1024;

    /** A ZIP file with many small files needs some seconds. */
    private static final Duration LONGEST_WAIT = Duration.ofSeconds(30);

    private final VirusScanProperties settings;
    private final int longestWait;

    @Autowired
    VirusScanner(VirusScanProperties settings) {
        this(settings, LONGEST_WAIT);
    }

    /** For tests, which cannot wait that long. */
    VirusScanner(VirusScanProperties settings, Duration longestWait) {
        this.settings = settings;
        this.longestWait = Math.toIntExact(longestWait.toMillis());
    }

    public boolean isOn() {
        return settings.isOn();
    }

    /**
     * Do not call it inside a transaction, because it can take seconds.
     *
     * @throws VirusScannerException when ClamAV does not answer. The file could be anything, so do not keep it
     */
    public boolean findsVirus(InputStreamSource file) {
        String answer = ask(file);

        if (answer.endsWith(" OK")) {
            return false;
        }

        if (answer.endsWith(" FOUND")) {
            log.warn("ClamAV refused a file: {}", answer);

            return true;
        }

        throw new VirusScannerException("ClamAV could not check a file: " + answer);
    }

    private String ask(InputStreamSource file) {
        try (Socket socket = new Socket();
                InputStream content = file.getInputStream()) {

            socket.connect(new InetSocketAddress(settings.host(), settings.port()), longestWait);
            socket.setSoTimeout(longestWait);
            send(content, new DataOutputStream(new BufferedOutputStream(socket.getOutputStream())));

            // ClamAV closes the connection after its answer.
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.US_ASCII).trim();
        } catch (IOException exception) {
            throw new VirusScannerException("ClamAV did not answer: " + exception.getMessage());
        }
    }

    /** Each part starts with its size. A part of the size zero is the end. */
    private static void send(InputStream content, DataOutputStream scanner) throws IOException {
        byte[] part = new byte[PART_SIZE];
        int size;

        scanner.write(START);

        while ((size = content.read(part)) != -1) {
            scanner.writeInt(size);
            scanner.write(part, 0, size);
        }

        scanner.writeInt(0);
        scanner.flush();
    }
}
