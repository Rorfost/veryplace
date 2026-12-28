package com.veryplace.bookmarks.internal.website;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.WebsiteAddress;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SchemePortResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.DefaultSchemePortResolver;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.ManagedHttpClientConnectionFactory;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.config.Http1Config;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Opens a website that a user typed, and reads its title. This is the only class that opens addresses from users.
 *
 * <p>The address can lead anywhere, so a visit has strict limits:
 *
 * <ul>
 *   <li>It reaches only computers on the public internet, see {@link PublicAddresses}.
 *   <li>It uses only the normal ports of websites.
 *   <li>It checks every address again that a website sends it to.
 *   <li>It ends after a few seconds and after 1 MB, also when the website wants to go on forever.
 *   <li>It runs no code of the website, and sends no cookies and nothing about the user.
 * </ul>
 */
@Slf4j
@Component
public class WebsiteVisitor {

    /** More would only wait. Every visit uses one connection. */
    public static final int MOST_AT_ONCE = 10;

    private static final Duration LONGEST_VISIT = Duration.ofSeconds(10);
    private static final Timeout LONGEST_SILENCE = Timeout.ofSeconds(5);
    private static final int MAX_BYTES = 1024 * 1024;
    private static final int MOST_PAGES = 6;

    private static final Http1Config SMALL_HEADERS = Http1Config.custom()
            .setMaxHeaderCount(200)
            .setMaxLineLength(32 * 1024)
            .build();

    /** Such as "accounts.google.com" for a private document. Its title says nothing about the bookmark. */
    private static final Pattern LOGIN = Pattern.compile(
            "(^|[./_-])(accounts?|auth|authwall|log-?in|sign-?in|servicelogin|sso)([./?_-]|$)",
            Pattern.CASE_INSENSITIVE);

    private final CloseableHttpClient http;
    private final Duration longestVisit;

    @Autowired
    WebsiteVisitor(FrontendProperties frontend) {
        this(
                new PublicAddresses(InetAddress::getAllByName),
                DefaultSchemePortResolver.INSTANCE,
                LONGEST_VISIT,
                frontend.address());
    }

    WebsiteVisitor(DnsResolver addresses, SchemePortResolver ports, Duration longestVisit, String ourAddress) {
        this.longestVisit = longestVisit;

        this.http = HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setDnsResolver(addresses)
                        .setSchemePortResolver(ports)
                        .setConnectionFactory(ManagedHttpClientConnectionFactory.builder()
                                .http1Config(SMALL_HEADERS)
                                .build())
                        .setDefaultConnectionConfig(ConnectionConfig.custom()
                                .setConnectTimeout(LONGEST_SILENCE)
                                .setSocketTimeout(LONGEST_SILENCE)
                                .build())
                        .setMaxConnTotal(MOST_AT_ONCE)
                        .setMaxConnPerRoute(MOST_AT_ONCE)
                        .build())
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setResponseTimeout(LONGEST_SILENCE)
                        .build())
                .setConnectionReuseStrategy((_, _, _) -> false)
                // We follow redirects ourselves, because we must check each address.
                .disableRedirectHandling()
                .disableCookieManagement()
                .disableAuthCaching()
                .disableAutomaticRetries()
                .setUserAgent("Mozilla/5.0 (compatible; VeryPlace; +" + ourAddress + ")")
                .build();
    }

    /**
     * It can take seconds, so do not call it inside a transaction.
     *
     * @return empty when the website does not answer with a page that everybody can read
     */
    public Optional<PageDetails> visit(String url) {
        Instant end = Instant.now().plus(longestVisit);
        String address = url;

        try {
            for (int page = 1; page <= MOST_PAGES && address != null; page++) {
                Answer answer = open(address, end);

                if (answer.details() != null) {
                    return Optional.of(answer.details());
                }

                address = answer.nextAddress();
            }
        } catch (IOException | RuntimeException exception) {
            // Without the address, because it is private.
            log.info("A website did not answer: {}", exception.getClass().getSimpleName());
        }

        return Optional.empty();
    }

    private Answer open(String url, Instant end) throws IOException {
        if (!hasNormalPort(url)) {
            return Answer.NOTHING;
        }

        var request = new HttpGet(url);
        request.setHeader(HttpHeaders.ACCEPT, "text/html,application/xhtml+xml");

        // A website could send one letter every second, and then no other limit would stop it.
        long timeLeft = Math.max(0, Duration.between(Instant.now(), end).toMillis());
        CompletableFuture.delayedExecutor(timeLeft, TimeUnit.MILLISECONDS).execute(request::cancel);

        ClassicHttpResponse response = http.executeOpen(null, request, null);

        try {
            return read(response, url);
        } finally {
            // Ends the connection, also in the middle of a page.
            request.cancel();
            closeQuietly(response);
        }
    }

    private static Answer read(ClassicHttpResponse response, String url) throws IOException {
        Header location = response.getFirstHeader(HttpHeaders.LOCATION);

        if (response.getCode() / 100 == 3 && location != null) {
            return new Answer(null, nextAddress(url, location.getValue()));
        }

        ContentType type = ContentType.parseLenient(
                response.getEntity() == null ? null : response.getEntity().getContentType());

        if (response.getCode() / 100 != 2 || !isPage(type)) {
            return Answer.NOTHING;
        }

        // Do not close it here, because this would first load the rest of the page.
        byte[] content = response.getEntity().getContent().readNBytes(MAX_BYTES);

        return new Answer(PageDetails.read(content, type.getCharset()), null);
    }

    /** Returns {@code null} when we must not or need not go there. */
    private static String nextAddress(String url, String location) {
        String next = URI.create(url).resolve(location).toString();

        return WebsiteAddress.read(next)
                .filter(website ->
                        !LOGIN.matcher(website.domain() + pathOf(website)).find())
                .map(WebsiteAddress::toString)
                .orElse(null);
    }

    private static String pathOf(WebsiteAddress website) {
        return website.rest().split("[?#]", 2)[0];
    }

    private static boolean isPage(ContentType type) {
        return type != null
                && (type.isSameMimeType(ContentType.TEXT_HTML)
                        || type.isSameMimeType(ContentType.APPLICATION_XHTML_XML));
    }

    /** Other ports belong to other programs. Nobody can use us to find out which ones are open. */
    private static boolean hasNormalPort(String url) {
        return WebsiteAddress.read(url)
                .filter(website -> switch (website.port()) {
                    case -1 -> true;
                    case 80 -> website.scheme().equals("http");
                    case 443 -> website.scheme().equals("https");
                    default -> false;
                })
                .isPresent();
    }

    private static void closeQuietly(ClassicHttpResponse response) {
        try {
            response.close();
        } catch (IOException _) {
            // We ended the connection ourselves, so this is normal.
        }
    }

    @PreDestroy
    void close() throws IOException {
        http.close();
    }

    /** Either the details of a page, or the next address to open, or nothing. */
    private record Answer(PageDetails details, String nextAddress) {

        static final Answer NOTHING = new Answer(null, null);
    }
}
