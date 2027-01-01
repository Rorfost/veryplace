package com.veryplace.ownership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.access.internal.web.BlockedPersonItem;
import com.veryplace.access.internal.web.PersonItem;
import com.veryplace.access.internal.web.SharedThingItem;
import com.veryplace.access.internal.web.SharedWithMeItem;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.internal.photo.PhotoItem;
import com.veryplace.account.internal.sessions.SessionItem;
import com.veryplace.bookmarks.internal.web.BookmarkItem;
import com.veryplace.collections.internal.OpenDoorItem;
import com.veryplace.collections.internal.web.AddedThingsItem;
import com.veryplace.collections.internal.web.CollectionItem;
import com.veryplace.collections.internal.web.MyWorkItem;
import com.veryplace.collections.internal.web.PlaceItem;
import com.veryplace.collections.internal.web.SectionItem;
import com.veryplace.collections.internal.web.ThingLinkItem;
import com.veryplace.collections.internal.web.ThingLinksItem;
import com.veryplace.collections.internal.web.WorkItem;
import com.veryplace.comments.internal.web.CommentItem;
import com.veryplace.community.internal.web.FollowerItem;
import com.veryplace.feedback.internal.messages.FeedbackItem;
import com.veryplace.files.internal.web.FileItem;
import com.veryplace.files.internal.web.WaitingFileItem;
import com.veryplace.notes.internal.web.NoteItem;
import com.veryplace.notes.internal.web.NotePictureItem;
import com.veryplace.notes.internal.web.NoteVersionItem;
import com.veryplace.profiles.internal.web.ProfileThingItem;
import com.veryplace.sharing.internal.links.LinkItem;
import com.veryplace.sharing.internal.secrets.SecretItem;
import com.veryplace.sharing.internal.texts.TextItem;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.tags.internal.web.TagItem;
import com.veryplace.tasks.internal.web.TaskItem;
import com.veryplace.trash.internal.web.TrashedNoteItem;
import com.veryplace.votes.internal.web.VoteAnswerItem;
import com.veryplace.votes.internal.web.VoteItem;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Checks every address of our API, also the ones that we add later. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    TestUsers.class,
    OwnershipCheck.class,
    RoleCheck.class,
    // Add every PrivateItem here.
    SessionItem.class,
    LinkItem.class,
    TextItem.class,
    SecretItem.class,
    FileItem.class,
    CollectionItem.class,
    PlaceItem.class,
    WorkItem.class,
    MyWorkItem.class,
    VoteItem.class,
    VoteAnswerItem.class,
    AddedThingsItem.class,
    SectionItem.class,
    ThingLinksItem.class,
    ThingLinkItem.class,
    WaitingFileItem.class,
    SharedThingItem.class,
    PersonItem.class,
    SharedWithMeItem.class,
    BlockedPersonItem.class,
    OpenDoorItem.class,
    NoteItem.class,
    NoteVersionItem.class,
    NotePictureItem.class,
    PhotoItem.class,
    TagItem.class,
    TaskItem.class,
    BookmarkItem.class,
    TrashedNoteItem.class,
    FeedbackItem.class,
    ProfileThingItem.class,
    FollowerItem.class,
    CommentItem.class,
    FileStorageTestConfiguration.class
})
@SpringBootTest
@AutoConfigureMockMvc
class OwnershipTests {

    /** Anyone can open these without a login. Add one only on purpose. */
    private static final Set<String> PUBLIC = Set.of(
            "GET /api/v1/csrf-token",
            // A service watches if the app works.
            "GET /api/v1/status",
            // They must work when nobody can log in, because the database is away.
            "GET /api/v1/health",
            "GET /api/v1/health/services",
            "POST /api/v1/auth/signup",
            "POST /api/v1/auth/verify-email",
            "POST /api/v1/auth/resend-verification",
            "POST /api/v1/auth/login",
            "POST /api/v1/auth/logout",
            "POST /api/v1/auth/forgot-password",
            "POST /api/v1/auth/reset-password",
            "POST /api/v1/auth/undo-email-change",
            "POST /api/v1/auth/restore-account",
            // Visitors open what other people shared.
            "GET /api/v1/shared-items/{code}",
            "GET /api/v1/shared-items/{username}/{name}",
            "POST /api/v1/shared-items/{code}/opens",
            "POST /api/v1/shared-items/{username}/{name}/opens",
            "GET /api/v1/shared-files/{downloadKey}",
            "GET /api/v1/shared-pictures/{pictureKey}/notes/{noteId}/pictures/{pictureId}",
            "GET /api/v1/shared-pictures/{pictureKey}/files/{fileId}",
            "GET /api/v1/shared-pictures/{pictureKey}/cover",
            "GET /api/v1/shared-pictures/{pictureKey}/qr-code",
            "GET /api/v1/shared-covers/{pictureId}",
            "GET /api/v1/shared-collection",
            "GET /api/v1/shared-collection/notes/{noteId}",
            "GET /api/v1/shared-collection/votes",
            "GET /api/v1/shared-collection/work",
            "POST /api/v1/shared-collection/files/{fileId}/downloads",
            // Everybody can add something to a collection whose owner wants it.
            "GET /api/v1/collecting",
            "POST /api/v1/collecting/things",
            "POST /api/v1/collecting/files",
            "POST /api/v1/stopped-follows",
            "DELETE /api/v1/collecting/things/{sentThingId}",
            // Everybody can see a profile that is on.
            "GET /api/v1/profiles/{username}",
            "GET /api/v1/profiles/{username}/photos/{photoId}",
            "GET /api/v1/profiles/{username}/community",
            // Their owners want everybody to find them.
            "GET /api/v1/public-collections",
            "GET /api/v1/shared-collection/community",
            // On every page, also before a login.
            "GET /api/v1/announcement",
            "POST /api/v1/visits",
            // Everybody can tell us about something harmful.
            "POST /api/v1/content-reports",
            // Guests share something without an account.
            "GET /api/v1/guest-sharing",
            "POST /api/v1/guest-links",
            "POST /api/v1/guest-texts",
            "DELETE /api/v1/guest-items/{itemId}");

    /** They need a login, but every user may do them with the public page or collection of somebody else. */
    private static final Set<String> WITH_PUBLIC_THINGS = Set.of(
            "PUT /api/v1/public-collections/{collectionId}/thanks",
            "DELETE /api/v1/public-collections/{collectionId}/thanks",
            "PUT /api/v1/profiles/{username}/follow",
            "DELETE /api/v1/profiles/{username}/follow");

    @Autowired
    MockMvc mvc;

    @Autowired
    RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Autowired
    TestUsers users;

    @Autowired
    OwnershipCheck ownership;

    @Autowired
    RoleCheck roles;

    @Autowired
    ObjectProvider<PrivateItem> privateItems;

    @Autowired
    ObjectProvider<SharedPrivateItem> sharedItems;

    List<ApiAddress> addresses;

    @BeforeEach
    void readTheAddresses() {
        addresses = ApiAddress.allFrom(requestMappingHandlerMapping).stream()
                .filter(address -> address.path().startsWith("/api/"))
                .toList();
    }

    @Test
    void onlyPublicAddressesWorkWithoutALogin() throws Exception {
        var open = Stream.<String>builder();

        for (ApiAddress address : addresses) {
            if (statusOf(requestTo(address).with(csrf().asHeader())) != 401) {
                open.add(address.toString());
            }
        }

        assertThat(open.build()).containsExactlyInAnyOrderElementsOf(PUBLIC);
    }

    @Test
    void everyChangeNeedsTheCsrfToken() throws Exception {
        for (ApiAddress address : addresses) {
            // The counter changes nothing for anybody.
            if (!address.isRead() && !address.path().equals("/api/v1/visits")) {
                assertThat(statusOf(requestTo(address))).as(address.toString()).isEqualTo(403);
            }
        }
    }

    /** Without the ID of the user, a method cannot know whose data it may show or change. */
    @Test
    void everyPrivateAddressAsksWhoIsLoggedIn() {
        var forgotten = privateAddresses()
                .filter(address -> Stream.of(address.handler().getMethodParameters())
                        .noneMatch(parameter -> parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                                && parameter.getParameterType().equals(UUID.class)));

        assertThat(forgotten)
                .as("Add \"@AuthenticationPrincipal UUID accountId\"")
                .isEmpty();
    }

    @Test
    void everyPrivateItemBelongsToOneUser() throws Exception {
        var forgotten = privateAddresses()
                .filter(address -> address.path().contains("{"))
                .filter(address -> !WITH_PUBLIC_THINGS.contains(address.toString()))
                .filter(address -> privateItems.stream().noneMatch(address::isPartOf));

        assertThat(forgotten).as("Write a PrivateItem for these addresses").isEmpty();

        checkEach(privateItems.stream(), ownership::check);
    }

    /** With one more right, a person reaches more addresses. When the access ends, all of them are closed at once. */
    @Test
    void everyRightOpensOnlyItsOwnAddresses() throws Exception {
        assertThat(sharedItems.stream()).hasSize(15);

        checkEach(sharedItems.stream(), roles::check);
    }

    /** For all other users, the admin area looks like addresses that do not exist. */
    @Test
    void onlyTheAdminReachesTheAdminArea() throws Exception {
        TestUser admin = users.createAdminAndLogIn();
        TestUser stranger = users.createAndLogIn();
        var missing = problemOf(get("/api/v1/nothing").with(stranger));

        for (ApiAddress address : adminAddresses()) {
            assertThat(problemOf(requestTo(address).with(stranger)))
                    .as("%s must look like an address that does not exist", address)
                    .isEqualTo(missing);

            // The admin has not opened the area with the second check yet.
            if (!address.path().equals("/api/v1/admin/access")) {
                assertThat(problemOf(requestTo(address).with(admin)))
                        .as(address.toString())
                        .containsEntry("code", "ADMIN_LOCKED");
            }
        }
    }

    private interface Check<T> {

        void run(T item) throws Exception;
    }

    /** Several at once, because every check makes its own users and there are thousands of requests. */
    private static <T> void checkEach(Stream<T> items, Check<T> check) throws Exception {
        try (var threads = Executors.newFixedThreadPool(4)) {
            List<Future<Void>> running = items.map(item -> threads.submit(() -> {
                        // Some parts of the app ask for the request. Spring makes one only for the thread of the test.
                        RequestContextHolder.setRequestAttributes(
                                new ServletRequestAttributes(new MockHttpServletRequest()));
                        check.run(item);

                        return (Void) null;
                    }))
                    .toList();

            for (Future<Void> each : running) {
                each.get();
            }
        }
    }

    private List<ApiAddress> adminAddresses() {
        return addresses.stream().filter(OwnershipTests::isForAdmin).toList();
    }

    private static boolean isForAdmin(ApiAddress address) {
        return address.path().startsWith("/api/v1/admin/");
    }

    /** Without the address, which every error repeats. */
    private Map<String, Object> problemOf(MockHttpServletRequestBuilder request) throws Exception {
        Map<String, Object> problem =
                JsonPath.read(mvc.perform(request).andReturn().getResponse().getContentAsString(), "$");
        problem.remove("instance");

        return problem;
    }

    /**
     * Each one is about the data of one user. The admin area is not, and its own check is in
     * {@link #onlyTheAdminReachesTheAdminArea}.
     */
    private Stream<ApiAddress> privateAddresses() {
        return addresses.stream()
                .filter(address -> !PUBLIC.contains(address.toString()))
                .filter(address -> !isForAdmin(address));
    }

    private static MockHttpServletRequestBuilder requestTo(ApiAddress address) {
        return request(
                address.method(),
                address.path().replaceAll("\\{[^}]+}", UUID.randomUUID().toString()));
    }

    private int statusOf(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse().getStatus();
    }
}
