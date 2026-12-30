package com.veryplace;

import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.common.internal.ratelimit.TestLimits;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * For tests that need a real server: with cookies, broken connections and the address of the visitor. All classes with
 * this annotation share one app. Most tests do not need it and use {@link AppTest}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
// As on the real site, behind a proxy. So each test can choose its own network address.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "FORWARD_HEADERS_STRATEGY=native")
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestLimits.class,
    TestPages.class
})
@MockitoSpyBean(types = PasswordEncoder.class)
public @interface ServerTest {}
