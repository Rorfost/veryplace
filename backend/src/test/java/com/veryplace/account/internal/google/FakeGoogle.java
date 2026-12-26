package com.veryplace.account.internal.google;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/** A small copy of Google's login on this computer. It checks our requests, so a missing check of ours is seen. */
class FakeGoogle {

    static final String CLIENT_ID = "test-client";
    static final String CLIENT_SECRET = "test-client-secret";
    static final String ACCESS_TOKEN = "secret-access-token";
    static final String REFRESH_TOKEN = "secret-refresh-token";

    private static final String ISSUER = "https://accounts.google.com";

    private final RSAKey key = newKey();
    private final RSAKey unknownKey = newKey();
    private final Map<String, Approval> approvals = new ConcurrentHashMap<>();
    private final Map<String, byte[]> photos = new ConcurrentHashMap<>();
    private final HttpServer server;

    FakeGoogle() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }

        server.createContext("/token", this::exchangeCode);
        server.createContext("/keys", exchange -> answer(exchange, 200, new JWKSet(key.toPublicJWK()).toString()));
        server.createContext("/photos/", this::showPhoto);
        server.createContext("/moved/", FakeGoogle::redirect);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    String address(String path) {
        return "http://localhost:" + server.getAddress().getPort() + path;
    }

    /** From now on, Google has a photo at this address. */
    void addPhoto(String path, byte[] content) {
        photos.put(path, content);
    }

    private void showPhoto(HttpExchange exchange) throws IOException {
        byte[] photo = photos.get(exchange.getRequestURI().getPath());

        if (photo == null) {
            answer(exchange, 404, "{}");
            return;
        }

        exchange.sendResponseHeaders(200, photo.length);

        try (exchange) {
            exchange.getResponseBody().write(photo);
        }
    }

    private static void redirect(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders()
                .set("Location", exchange.getRequestURI().getPath().replace("/moved/", "/photos/"));
        answer(exchange, 302, "{}");
    }

    /** The user chooses an account on Google's page. Returns the code that the browser brings back to us. */
    String approve(URI loginPage, Map<String, Object> claims) {
        return approve(loginPage, claims, false);
    }

    String approveWithAFalseSignature(URI loginPage, Map<String, Object> claims) {
        return approve(loginPage, claims, true);
    }

    private String approve(URI loginPage, Map<String, Object> claims, boolean hasFalseSignature) {
        var code = "secret-code-" + UUID.randomUUID();
        approvals.put(code, new Approval(parameters(loginPage), claims, hasFalseSignature));

        return code;
    }

    static Map<String, String> parameters(URI address) {
        var parameters = new HashMap<String, String>();

        UriComponentsBuilder.fromUri(address)
                .build(true)
                .getQueryParams()
                .toSingleValueMap()
                .forEach((name, value) -> parameters.put(name, UriUtils.decode(value, StandardCharsets.UTF_8)));

        return parameters;
    }

    private void exchangeCode(HttpExchange exchange) throws IOException {
        var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        var form = parameters(URI.create("/?" + body.replace("+", "%20")));

        // A code works only once.
        var approval = approvals.remove(form.getOrDefault("code", ""));

        if (approval == null || !approval.accepts(form) || !hasOurSecret(exchange)) {
            answer(exchange, 400, "{\"error\":\"invalid_grant\"}");
            return;
        }

        answer(exchange, 200, """
                {"access_token":"%s","refresh_token":"%s","expires_in":3599,"token_type":"Bearer","id_token":"%s"}
                """.formatted(ACCESS_TOKEN, REFRESH_TOKEN, idToken(approval)));
    }

    private static boolean hasOurSecret(HttpExchange exchange) {
        var secret =
                Base64.getEncoder().encodeToString((CLIENT_ID + ":" + CLIENT_SECRET).getBytes(StandardCharsets.UTF_8));

        return ("Basic " + secret).equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private String idToken(Approval approval) {
        var claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(CLIENT_ID)
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .claim("nonce", approval.request().get("nonce"));

        // Last, so a test can also change the values above.
        approval.claims().forEach(claims::claim);

        var token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims.build());

        try {
            token.sign(new RSASSASigner(approval.hasFalseSignature() ? unknownKey : key));
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }

        return token.serialize();
    }

    private static void answer(HttpExchange exchange, int status, String body) throws IOException {
        var bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);

        try (exchange) {
            exchange.getResponseBody().write(bytes);
        }
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("test-key").generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record Approval(Map<String, String> request, Map<String, Object> claims, boolean hasFalseSignature) {

        boolean accepts(Map<String, String> form) {
            return "authorization_code".equals(form.get("grant_type"))
                    && request.get("redirect_uri").equals(form.get("redirect_uri"))
                    && request.get("code_challenge").equals(sha256(form.getOrDefault("code_verifier", "")));
        }

        private static String sha256(String text) {
            try {
                var hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.US_ASCII));

                return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (NoSuchAlgorithmException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
