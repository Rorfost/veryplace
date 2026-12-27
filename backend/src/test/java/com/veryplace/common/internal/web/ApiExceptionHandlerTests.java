package com.veryplace.common.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.jayway.jsonpath.JsonPath;
import com.veryplace.common.ApiException;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(ApiExceptionHandlerTests.TestController.class)
@Import(ApiExceptionHandlerTests.TestController.class)
@ExtendWith(OutputCaptureExtension.class)
@WithMockUser
class ApiExceptionHandlerTests {

    @Autowired
    MockMvc mvc;

    @Test
    void listsEveryWrongField() throws Exception {
        postJson("""
                {"name": "", "email": "wrong-value"}""")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Some fields are not correct. Check them and try again."))
                .andExpect(jsonPath("$.instance").value("/test/items"))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "email")))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value("must not be blank"));
    }

    @Test
    void neverSendsBackTheWrongValue() throws Exception {
        postJson("""
                {"name": "Raj", "email": "wrong-value"}""")
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("wrong-value"))));
    }

    @Test
    void keepsMessagesInEnglishForEveryBrowserLanguage() throws Exception {
        mvc.perform(post("/test/items")
                        .with(csrf().asHeader())
                        .header("Accept-Language", "de")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "email": "raj@example.com"}"""))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
    }

    @Test
    void namesTheWrongParameter() throws Exception {
        mvc.perform(get("/test/items").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("must be less than or equal to 100"));
    }

    @Test
    void namesTheParameterWithTheWrongType() throws Exception {
        mvc.perform(get("/test/items/wrong-value"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("id"))
                .andExpect(jsonPath("$.errors[0].message").value("is not valid"))
                .andExpect(jsonPath("$.detail").value(not(containsString("wrong-value"))));
    }

    // Spring's own message for this case includes the wrong value and the Java type.
    @Test
    void hidesTheWrongTypeInsideAFilter() throws Exception {
        mvc.perform(get("/test/filter").param("page", "wrong-value"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").value("is not valid"))
                .andExpect(content().string(not(containsString("wrong-value"))))
                .andExpect(content().string(not(containsString("java."))));
    }

    @Test
    void leavesTheFieldOutWhenTheWholeRequestIsWrong() throws Exception {
        mvc.perform(post("/test/ranges")
                        .with(csrf().asHeader())
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"start": 5, "end": 1}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").doesNotExist())
                .andExpect(jsonPath("$.errors[0].message").value("end must be after start"));
    }

    @Test
    void explainsBrokenJson() throws Exception {
        postJson("{\"name\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("We could not read the request. Check that it is valid JSON."));
    }

    // The JSON library names the wrong value and the Java type in its own message.
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                    {"color": "wrong-value"}                    | color
                    {"color": "RED"}                            | color
                    {"color": 0}                                | color
                    {"amount": "wrong-value"}                   | amount
                    {"dueAt": "wrong-value"}                    | dueAt
                    {"parts": "wrong-value"}                    | parts
                    {"parts": [{"amount": 1}, {"amount": {}}]}  | parts[1].amount
                    """)
    void namesTheFieldWithAWrongValue(String body, String field) throws Exception {
        postJson("/test/orders", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].message").value("is not valid"))
                .andExpect(content().string(not(containsString("wrong-value"))))
                .andExpect(content().string(not(containsString("java."))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "5", "\"red\"", "{\"color\": \"red\"", "{\"color\": red}"})
    void explainsAWrongRequestWithoutAField(String body) throws Exception {
        postJson("/test/orders", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void acceptsARightOrder() throws Exception {
        postJson("/test/orders", """
                {"color": "red", "amount": 2, "dueAt": "2026-12-24T10:30:00Z", "parts": [{"amount": 1}]}""").andExpect(status().isOk());
    }

    @Test
    void acceptsARequestOfExactlyOneMegabyte() throws Exception {
        postJson(itemWithSize(1024 * 1024)).andExpect(status().isOk());
    }

    @Test
    void refusesABiggerRequest() throws Exception {
        postJson(itemWithSize(1024 * 1024 + 1))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value("REQUEST_TOO_LARGE"))
                .andExpect(jsonPath("$.detail").value("This request is too large. Send less at once."));
    }

    // Spaces at the end keep the JSON valid.
    private static String itemWithSize(int bytes) {
        var item = """
                {"name": "Raj", "email": "raj@example.com"}""";

        return item + " ".repeat(bytes - item.length());
    }

    @Test
    void explainsAnUnknownAddress() throws Exception {
        mvc.perform(get("/test/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("This address does not exist."));
    }

    @Test
    void explainsAWrongMethod() throws Exception {
        mvc.perform(post("/test/crash").with(csrf().asHeader()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void sendsTheErrorOfAModule() throws Exception {
        mvc.perform(get("/test/taken"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("NAME_TAKEN"))
                .andExpect(jsonPath("$.detail").value("This name is already used. Choose another one."));
    }

    @Test
    void hidesACrashAndLogsItWithTheSameId(CapturedOutput output) throws Exception {
        String body = mvc.perform(get("/test/crash"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.detail").value("Something went wrong on our side. Try again later."))
                .andExpect(content().string(not(containsString("secret-detail"))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String errorId = JsonPath.read(body, "$.errorId");
        assertThat(output).contains(errorId).contains("secret-detail");
    }

    @Test
    void hidesTheReasonOfEveryServerError() throws Exception {
        mvc.perform(get("/test/unavailable"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.errorId").isNotEmpty())
                .andExpect(content().string(not(containsString("secret-detail"))));
    }

    /** The admin searches the logs for the ID of an account. */
    @Test
    void theLogsSayWhoseRequestFailed(CapturedOutput output) throws Exception {
        UUID accountId = UUID.randomUUID();
        var login = UsernamePasswordAuthenticationToken.authenticated(accountId, null, List.of());

        mvc.perform(get("/test/unavailable").with(authentication(login))).andExpect(status().isServiceUnavailable());

        assertThat(output).contains("accountId=" + accountId);
    }

    // The security layer answers these. Our handler must not turn them into a 500.
    @Test
    void leavesForbiddenToTheSecurityLayer() throws Exception {
        mvc.perform(get("/test/forbidden")).andExpect(status().isForbidden());
    }

    private ResultActions postJson(String json) throws Exception {
        return postJson("/test/items", json);
    }

    private ResultActions postJson(String address, String json) throws Exception {
        return mvc.perform(post(address)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    record CreateItemRequest(@NotBlank String name, @Email String email) {}

    record ItemFilter(@Max(100) Integer page) {}

    @EndAfterStart
    record Range(int start, int end) {}

    @Constraint(validatedBy = EndAfterStartValidator.class)
    @Retention(RetentionPolicy.RUNTIME)
    @interface EndAfterStart {

        String message() default "end must be after start";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    static class EndAfterStartValidator implements ConstraintValidator<EndAfterStart, Range> {

        @Override
        public boolean isValid(Range range, ConstraintValidatorContext context) {
            return range.end() > range.start();
        }
    }

    static class NameTakenException extends ApiException {

        NameTakenException() {
            super(HttpStatus.CONFLICT, "NAME_TAKEN", "This name is already used. Choose another one.");
        }
    }

    enum Color {
        @JsonProperty("red")
        RED
    }

    record Order(Color color, Integer amount, Instant dueAt, List<Part> parts) {}

    record Part(Integer amount) {}

    @RestController
    static class TestController {

        @PostMapping("/test/orders")
        void order(@RequestBody Order order) {}

        @PostMapping("/test/items")
        void create(@Valid @RequestBody CreateItemRequest request) {}

        @GetMapping("/test/items")
        void list(@RequestParam @Max(100) int size) {}

        @GetMapping("/test/items/{id}")
        void find(@PathVariable UUID id) {}

        @GetMapping("/test/filter")
        void filter(@Valid ItemFilter filter) {}

        // The limit on "size" makes Spring check the whole method, which is a different error type.
        @PostMapping("/test/ranges")
        void createRange(@Valid @RequestBody Range range, @RequestParam @Max(100) int size) {}

        @GetMapping("/test/taken")
        void taken() {
            throw new NameTakenException();
        }

        @GetMapping("/test/crash")
        void crash() {
            throw new IllegalStateException("secret-detail");
        }

        @GetMapping("/test/unavailable")
        void unavailable() {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "secret-detail");
        }

        @GetMapping("/test/forbidden")
        void forbidden() {
            throw new AccessDeniedException("secret-detail");
        }
    }
}
