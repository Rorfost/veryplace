package com.veryplace.storage.internal.provider;

import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import com.veryplace.storage.UnsupportedContentException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.io.Resource;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Keeps the files in ImageKit. This is the only class that talks to it.
 *
 * <p>Every file is private there: it opens only with an address that we signed. Never pass on an error of ImageKit,
 * because it can hold such an address.
 */
class ImageKitStorage implements FileStorage {

    private static final int MAX_RETRIES = 2;
    private static final Duration CONNECT_WITHIN = Duration.ofSeconds(5);

    /** For the whole file, because we read it only as fast as the visitor does. */
    private static final Duration LONGEST_DOWNLOAD = Duration.ofMinutes(10);

    /** ImageKit checks the end only when we start to read. */
    private static final Duration ADDRESS_WORKS_FOR = Duration.ofMinutes(5);

    /** Without this, ImageKit makes pictures smaller, so the visitor would not get the same file. */
    private static final String ORIGINAL_FILE = "?tr=orig-true";

    private final ImageKitProperties settings;
    private final StoredFiles storedFiles;
    private final RestClient api;
    private final RestClient downloads;
    private final RetryTemplate retries;

    ImageKitStorage(ImageKitProperties settings, StoredFiles storedFiles) {
        this.settings = settings;
        this.storedFiles = storedFiles;

        HttpClient connections =
                HttpClient.newBuilder().connectTimeout(CONNECT_WITHIN).build();

        this.api = RestClient.builder()
                .requestFactory(requests(connections, settings.longestWait()))
                .defaultHeaders(headers -> headers.setBasicAuth(settings.privateKey(), ""))
                .build();
        this.downloads = RestClient.builder()
                .requestFactory(requests(connections, LONGEST_DOWNLOAD))
                .build();

        // Only for problems that can go away by themselves. A wrong key or a full storage stays.
        this.retries = new RetryTemplate(RetryPolicy.builder()
                .includes(
                        ResourceAccessException.class,
                        HttpServerErrorException.class,
                        HttpClientErrorException.TooManyRequests.class)
                .maxRetries(MAX_RETRIES)
                .delay(settings.retryDelay())
                .multiplier(3)
                .timeout(settings.longestWait())
                .build());
    }

    private static JdkClientHttpRequestFactory requests(HttpClient connections, Duration longestAnswer) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(connections);
        requests.setReadTimeout(longestAnswer);

        return requests;
    }

    @Override
    public boolean isOn() {
        return true;
    }

    /** Somebody waits for the answer, so there is no second try. */
    @Override
    public void checkConnection() {
        hideErrors(
                "answer a check",
                () -> api.get()
                        .uri(settings.apiAddress() + "/files?limit=1")
                        .retrieve()
                        .toBodilessEntity());
    }

    @Override
    public void save(FileKey key, Resource content) {
        UploadedFile uploaded = ask("save a file", () -> upload(key, content));

        // Before the checks, so we can also delete a file that we refuse.
        storedFiles.remember(key, uploaded.fileId());

        if (uploaded.size() != sizeOf(content)) {
            throw new StorageException("ImageKit did not get the whole file");
        }

        check(ask("check a file", () -> readDetails(uploaded.fileId())));
    }

    private UploadedFile upload(FileKey key, Resource content) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", filePart(key, content));
        form.add("fileName", key.value());
        form.add("folder", settings.folder());
        form.add("useUniqueFileName", "false");
        form.add("isPrivateFile", "true");

        return api.post()
                .uri(settings.uploadAddress())
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .requiredBody(UploadedFile.class);
    }

    /** ImageKit needs a file name here, or it reads the content as an address. */
    private static HttpEntity<Resource> filePart(FileKey key, Resource content) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDispositionFormData("file", key.value());
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

        return new HttpEntity<>(content, headers);
    }

    private static long sizeOf(Resource content) {
        try {
            return content.contentLength();
        } catch (IOException exception) {
            throw new StorageException("The size of the file could not be read");
        }
    }

    private FileDetails readDetails(String fileId) {
        return api.get()
                .uri(settings.apiAddress() + "/files/{fileId}/details", fileId)
                .retrieve()
                .requiredBody(FileDetails.class);
    }

    private static void check(FileDetails details) {
        if (!details.isPrivateFile()) {
            throw new StorageException("The file is not private in ImageKit");
        }

        // ImageKit looks at the content, not at the name. It saves a web page, but never shows it again.
        if (details.mime() != null && details.mime().toLowerCase(Locale.ROOT).startsWith("text/html")) {
            throw new UnsupportedContentException("ImageKit does not give web pages back");
        }
    }

    @Override
    public InputStream open(FileKey key) {
        return ask(
                "open a file",
                () -> downloads
                        .get()
                        .uri(signedAddress(key))
                        // The caller reads the content later, so the answer must stay open.
                        .exchange((request, response) -> bodyOf(response), false));
    }

    private static InputStream bodyOf(RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse response)
            throws IOException {

        if (response.getStatusCode().is2xxSuccessful()) {
            return response.getBody();
        }

        try (ClientHttpResponse refused = response) {
            throw response.createException();
        }
    }

    private URI signedAddress(FileKey key) {
        String path = settings.folder() + "/" + key.value() + ORIGINAL_FILE;
        long end = Instant.now().plus(ADDRESS_WORKS_FOR).getEpochSecond();

        return URI.create("%s/%s&ik-t=%d&ik-s=%s".formatted(settings.urlEndpoint(), path, end, sign(path + end)));
    }

    private String sign(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(settings.privateKey().getBytes(StandardCharsets.UTF_8), "HmacSHA1"));

            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Java cannot sign an address", exception);
        }
    }

    @Override
    public void delete(FileKey key) {
        List<String> fileIds =
                storedFiles.findServiceId(key).map(List::of).orElseGet(() -> ask("find a file", () -> search(key)));

        fileIds.forEach(fileId -> ask("delete a file", () -> deleteFromImageKit(fileId)));

        storedFiles.forget(key);
    }

    /**
     * For a file that we could not remember, for example after a crash. ImageKit finds a new file only after some seconds,
     * so wait some minutes before you delete such a file.
     */
    private List<String> search(FileKey key) {
        FoundFile[] found = api.get()
                .uri(settings.apiAddress() + "/files?searchQuery={query}", "name = \"%s\"".formatted(key.value()))
                .retrieve()
                .requiredBody(FoundFile[].class);

        return Arrays.stream(found)
                .filter(file -> key.value().equals(file.name()))
                .map(FoundFile::fileId)
                .toList();
    }

    private boolean deleteFromImageKit(String fileId) {
        try {
            api.delete()
                    .uri(settings.apiAddress() + "/files/{fileId}", fileId)
                    .retrieve()
                    .toBodilessEntity();

            return true;
        } catch (HttpClientErrorException.NotFound alreadyGone) {
            return false;
        }
    }

    /** Tries again after a short problem. */
    private <T> T ask(String action, Supplier<T> question) {
        return hideErrors(action, () -> retries.invoke(question));
    }

    /** Turns every error into one that is safe to log. */
    private static <T> T hideErrors(String action, Supplier<T> question) {
        try {
            return question.get();
        } catch (RestClientResponseException exception) {
            throw new StorageException("ImageKit refused to %s, status %d"
                    .formatted(action, exception.getStatusCode().value()));
        } catch (RestClientException exception) {
            throw new StorageException("ImageKit did not answer when we tried to %s".formatted(action));
        }
    }

    record UploadedFile(String fileId, long size) {}

    record FileDetails(String mime, boolean isPrivateFile) {}

    record FoundFile(String fileId, String name) {}
}
