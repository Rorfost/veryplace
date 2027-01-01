package com.veryplace;

import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUsers;
import com.veryplace.account.internal.deletion.DeletionSteps;
import com.veryplace.account.internal.emailchange.EmailChangeSteps;
import com.veryplace.account.internal.shared.NewPasswords;
import com.veryplace.account.internal.shared.SecurityHistory;
import com.veryplace.admin.TestAdmin;
import com.veryplace.bookmarks.internal.website.WebsiteVisitor;
import com.veryplace.collections.TestCollections;
import com.veryplace.common.LoginSessions;
import com.veryplace.common.internal.ratelimit.TestLimits;
import com.veryplace.files.internal.scan.VirusScanner;
import com.veryplace.sharing.internal.persistence.SharedTextRepository;
import com.veryplace.sharing.internal.persistence.ShortLinkRepository;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * For tests that need the whole app. All classes with this annotation share one app and one database, so each test makes
 * its own users. A class that adds its own beans or settings starts one more app, and that takes about 10 seconds.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    NoPlannedJobs.class,
    TestUsers.class,
    TestAdmin.class,
    TestCollections.class,
    TestLimits.class,
    DeletionSteps.class,
    EmailChangeSteps.class
})
// They work as always, but a test can ask what was called, or break one of them.
@MockitoSpyBean(
        types = {
            PasswordEncoder.class,
            VirusScanner.class,
            WebsiteVisitor.class,
            NewPasswords.class,
            LoginSessions.class,
            SecurityHistory.class,
            ShortLinkRepository.class,
            SharedTextRepository.class
        })
public @interface AppTest {}
