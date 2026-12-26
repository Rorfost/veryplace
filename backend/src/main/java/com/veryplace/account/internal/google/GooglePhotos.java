package com.veryplace.account.internal.google;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The photo of the Google account of a user. Google sends its address only during a login, so the session of the user
 * keeps the address. We never save the photo without the user, and never send the browser of the user to Google for it.
 */
@Slf4j
@Component
public class GooglePhotos {

    private static final String SAVED_ADDRESS = "googlePhoto";

    private static final Duration LONGEST_WAIT = Duration.ofSeconds(5);
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    /** Google sends a small one, such as ".../abc=s96-c". The number is its size in pixels. */
    private static final String SIZE_IN_THE_ADDRESS = "=s\\d+-c$";

    private static final String LARGE = "=s512-c";

    private final GoogleLoginProperties properties;
    private final RestClient google;

    GooglePhotos(GoogleLoginProperties properties) {
        this.properties = properties;

        // Without following a redirect. The other address could be anywhere.
        HttpClient connections = HttpClient.newBuilder()
                .connectTimeout(LONGEST_WAIT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(connections);
        requests.setReadTimeout(LONGEST_WAIT);

        this.google = RestClient.builder().requestFactory(requests).build();
    }

    /** @param address can be missing. Then the user has no photo there */
    void remember(HttpSession session, String address) {
        if (address != null && isFromGoogle(address)) {
            session.setAttribute(SAVED_ADDRESS, address);
        }
    }

    /** Says if the user can look at a photo from Google in this login. */
    public boolean hasPhoto(HttpSession session) {
        return session.getAttribute(SAVED_ADDRESS) != null;
    }

    /** It can take seconds, so do not call it inside a transaction. The content can be anything, so check it. */
    public byte[] download(HttpSession session) {
        if (!(session.getAttribute(SAVED_ADDRESS) instanceof String address)) {
            throw new GooglePhotoNotFoundException();
        }

        String large = address.replaceFirst(SIZE_IN_THE_ADDRESS, LARGE);

        // Google does not promise that other sizes work.
        return Stream.of(large, address)
                .distinct()
                .map(this::download)
                .flatMap(Optional::stream)
                .findFirst()
                .orElseThrow(GooglePhotoNotFoundException::new);
    }

    private Optional<byte[]> download(String address) {
        try {
            byte[] content = google.get()
                    .uri(URI.create(address))
                    .exchange((_, answer) -> answer.getStatusCode().is2xxSuccessful() ? read(answer.getBody()) : null);

            return Optional.ofNullable(content);
        } catch (RestClientException exception) {
            // Without the address, because it belongs to one person.
            log.warn("Google did not send a photo: {}", exception.getClass().getSimpleName());

            return Optional.empty();
        }
    }

    /** Returns {@code null} for a photo that is too large. */
    private static byte[] read(InputStream content) throws IOException {
        byte[] bytes = content.readNBytes(MAX_BYTES + 1);

        return bytes.length > MAX_BYTES ? null : bytes;
    }

    private boolean isFromGoogle(String address) {
        return address.matches(properties.photoAddresses());
    }
}
