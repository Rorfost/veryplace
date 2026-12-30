package com.veryplace.ownership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.TestPictures;
import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Proves that private items belong to one user. It tries every address of the item as the owner and as a stranger.
 *
 * <p>It cannot see an ID inside a request, such as the file for a new note. Test by hand that such an ID may not belong
 * to someone else.
 */
@TestComponent
class OwnershipCheck {

    private final MockMvc mvc;
    private final TestUsers users;
    private final List<ApiAddress> addresses;

    OwnershipCheck(MockMvc mvc, TestUsers users, RequestMappingHandlerMapping requestMappingHandlerMapping) {
        this.mvc = mvc;
        this.users = users;
        this.addresses = ApiAddress.allFrom(requestMappingHandlerMapping);
    }

    void check(PrivateItem item) throws Exception {
        TestUser owner = users.createAndLogIn();
        TestUser stranger = users.createAndLogIn();

        checkLists(item, owner, stranger);

        for (ApiAddress address : addresses) {
            if (address.isPartOf(item)) {
                checkAddress(item, address, owner, stranger);
            }
        }
    }

    List<ApiAddress> addressesOf(PrivateItem item) {
        return addresses.stream().filter(address -> address.isPartOf(item)).toList();
    }

    /** @param created the real address of the item */
    MockHttpServletResponse send(PrivateItem item, ApiAddress address, String created, TestUser user) throws Exception {
        String below = address.path().substring(item.address().length());

        return send(address, created + below, item.bodies().get(address.toString()), user);
    }

    private void checkLists(PrivateItem item, TestUser owner, TestUser stranger) throws Exception {
        String list = withoutLastPart(item.address());

        if (!canRead(list)) {
            return;
        }

        String created = item.create(owner.id());
        String id = lastPart(created);
        String listOfOwner = withoutLastPart(created);

        assertThat(send(HttpMethod.GET, listOfOwner, null, owner).getContentAsString())
                .as("GET %s must show the item to its owner", list)
                .contains(id);

        assertThat(send(HttpMethod.GET, listOfOwner, null, stranger).getContentAsString())
                .as("GET %s must not show the item to a stranger", list)
                .doesNotContain(id);
    }

    private void checkAddress(PrivateItem item, ApiAddress address, TestUser owner, TestUser stranger)
            throws Exception {

        // A new item each time, because the owner may delete it at the end.
        String created = item.createFor(address.toString(), owner.id());
        String missing = withoutLastPart(created) + "/" + UUID.randomUUID();
        String below = address.path().substring(item.address().length());
        String body = item.bodies().get(address.toString());

        String before = whatTheOwnerSees(item, created, owner);
        var answer = send(address, created + below, body, stranger);
        var answerForMissing = send(address, missing + below, body, stranger);

        assertThat(answer.getStatus())
                .as("%s must answer 404 to a stranger. For 400 or 415, add a correct body to bodies()", address)
                .isEqualTo(404);
        assertThat(withoutAddress(answer))
                .as("%s must answer the same as for an item that does not exist", address)
                .isEqualTo(withoutAddress(answerForMissing));
        assertThat(whatTheOwnerSees(item, created, owner))
                .as("%s must change nothing for a stranger", address)
                .isEqualTo(before);

        // Without this, an address that always answers 404 would look safe.
        assertThat(send(address, created + below, body, owner).getStatus())
                .as("%s must work for the owner", address)
                .isBetween(200, 299);
    }

    /** The item itself, or its place in the list when nobody can open a single item. */
    String whatTheOwnerSees(PrivateItem item, String created, TestUser owner) throws Exception {
        Optional<String> saved = item.findSaved(created);

        if (saved.isPresent()) {
            return saved.get();
        }

        boolean canReadItem = canRead(item.address());
        var answer = send(HttpMethod.GET, canReadItem ? created : withoutLastPart(created), null, owner);

        assertThat(answer.getStatus())
                .as("The owner must be able to read %s", item.address())
                .isEqualTo(200);

        if (canReadItem) {
            return answer.getContentAsString();
        }

        List<Object> inTheList =
                JsonPath.read(answer.getContentAsString(), "$..[?(@.id == '%s')]".formatted(lastPart(created)));
        assertThat(inTheList)
                .as("The owner must see %s in the list", item.address())
                .hasSize(1);

        return inTheList.toString();
    }

    private boolean canRead(String path) {
        return addresses.stream()
                .anyMatch(address -> address.isRead() && address.path().equals(path));
    }

    private MockHttpServletResponse send(ApiAddress address, String path, String body, TestUser user) throws Exception {
        if (!address.takesAFile()) {
            return send(address.method(), path, body, user);
        }

        byte[] picture = TestPictures.draw("png", 64, 64, Color.BLUE);
        var upload = multipart(path)
                .file(new MockMultipartFile("file", "picture.png", MediaType.IMAGE_PNG_VALUE, picture))
                .with(user);

        return mvc.perform(upload).andReturn().getResponse();
    }

    private MockHttpServletResponse send(HttpMethod method, String path, String body, TestUser user) throws Exception {
        var request = request(method, path).with(user);

        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }

        return mvc.perform(request).andReturn().getResponse();
    }

    /** The error repeats the address of the request. Everything else must be the same. */
    private static Map<String, Object> withoutAddress(MockHttpServletResponse error) throws Exception {
        Map<String, Object> problem = JsonPath.read(error.getContentAsString(), "$");
        problem.remove("instance");

        return problem;
    }

    private static String withoutLastPart(String path) {
        return path.substring(0, path.lastIndexOf('/'));
    }

    private static String lastPart(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
