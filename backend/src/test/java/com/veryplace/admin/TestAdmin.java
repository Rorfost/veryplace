package com.veryplace.admin;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Opens the admin area for tests, with the real password and a real code. */
@TestComponent
public class TestAdmin {

    /** The key in "config/application.yaml", without Base32. */
    private static final String KEY = "12345678901234567890";

    private final MockMvc mvc;
    private final TestUsers users;

    TestAdmin(MockMvc mvc, TestUsers users) {
        this.mvc = mvc;
        this.users = users;
    }

    /** A new admin who has just opened the area. */
    public TestUser createAndOpenArea() throws Exception {
        TestUser admin = users.createAdminAndLogIn();
        var response =
                open(admin, TestUsers.PASSWORD, currentCode()).andReturn().getResponse();

        return new TestUser(admin.id(), admin.email(), response.getCookie("__Host-session"));
    }

    public ResultActions open(TestUser user, String password, String code) throws Exception {
        return mvc.perform(post("/api/v1/admin/access")
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"password": "%s", "code": "%s"}
                        """.formatted(password, code)));
    }

    /** What the phone shows now. A second way to calculate it, so it can find a mistake in the first one. */
    public static String currentCode() throws Exception {
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(KEY.getBytes(StandardCharsets.US_ASCII), "HmacSHA1"));

        byte[] number = ByteBuffer.allocate(8)
                .putLong(Instant.now().getEpochSecond() / 30)
                .array();
        byte[] hash = mac.doFinal(number);
        int start = hash[19] & 15;

        int value = (hash[start] & 127) << 24
                | (hash[start + 1] & 255) << 16
                | (hash[start + 2] & 255) << 8
                | (hash[start + 3] & 255);

        return "%06d".formatted(value % 1_000_000);
    }
}
