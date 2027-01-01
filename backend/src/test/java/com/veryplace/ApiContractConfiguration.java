package com.veryplace;

import com.veryplace.account.internal.shared.ValidName;
import com.veryplace.common.AdminLockedException;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.ApiException;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.common.ValidEmail;
import com.veryplace.common.ValidPassword;
import com.veryplace.trash.TrashPosition;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.customizers.PropertyCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/** Adds to the API contract what springdoc cannot read from our controllers, mostly the errors. */
@TestConfiguration(proxyBeanMethods = false)
class ApiContractConfiguration {

    private static final String REPO = "https://github.com/Rorfost/veryplace";

    private static final String PROBLEM = "Problem";
    private static final String LOGIN = "login";
    private static final String CSRF_TOKEN = "csrfToken";

    /** The only change that needs no CSRF token. See {@code SecurityConfiguration}. */
    private static final String WITHOUT_CSRF_TOKEN = "/api/v1/visits";

    /** An example says more than "string". Only for fields that mean the same everywhere. */
    private static final Map<String, String> EXAMPLES = Map.of(
            "username", "asha",
            "url", "https://example.com/guide",
            "targetUrl", "https://example.com/guide",
            "shortUrl", "https://veryplace.example/s/k7m2xq9r");

    // Notes from one step to a later one. The later step removes them.
    private static final String ERRORS_OF_THIS_ADDRESS = "x-errors";
    private static final String NOT_EMPTY = "x-not-empty";
    private static final String LOGIN_NEEDED = "x-login-needed";

    private static final ErrorAnswer UNAUTHORIZED = new ErrorAnswer(401, "UNAUTHORIZED", "Log in to continue.");
    private static final ErrorAnswer FORBIDDEN =
            new ErrorAnswer(403, "FORBIDDEN", "The CSRF token is missing or old, or the user may not do this.");
    private static final ErrorAnswer SERVER_ERROR =
            new ErrorAnswer(500, "INTERNAL_SERVER_ERROR", "Something went wrong on our side. Try again later.");

    private static final ErrorAnswer VALIDATION_FAILED =
            new ErrorAnswer(400, "VALIDATION_FAILED", "Some fields are not correct. \"errors\" says which.");

    private static final List<ErrorAnswer> ERRORS_OF_A_BODY = List.of(
            VALIDATION_FAILED,
            new ErrorAnswer(400, "BAD_REQUEST", "We could not read the request. Check that it is valid JSON."),
            new ErrorAnswer(413, "REQUEST_TOO_LARGE", "This request is too large. Send less at once."));

    /** For a form with a file. Its size has an own error, FILE_TOO_LARGE. */
    private static final ErrorAnswer BROKEN_UPLOAD =
            new ErrorAnswer(400, "BAD_REQUEST", "The file is missing, or it did not arrive as a whole. Try again.");

    /** For an address that does not exist. Addresses of the admin area look like this to all other users. */
    private static final ErrorAnswer NOT_FOUND = new ErrorAnswer(404, "NOT_FOUND", "This address does not exist.");

    private static final ErrorAnswer ADMIN_LOCKED = ErrorAnswer.of(AdminLockedException.class);

    @Bean
    OpenAPI contract() {
        // This cursor is one text, but springdoc would show each value in it as an own parameter.
        SpringDocUtils.getConfig().addSimpleTypesForParameterObject(TrashPosition.class);

        return new OpenAPI()
                .info(new Info()
                        .title("VeryPlace API")
                        .version("v1")
                        .summary("Put anything together. Share it with one link.")
                        .description(introduction())
                        .license(new License().name("AGPL-3.0").identifier("AGPL-3.0-only"))
                        .contact(new Contact().name("VeryPlace on GitHub").url(REPO)))
                .externalDocs(new ExternalDocumentation()
                        .description("How the code works")
                        .url(REPO + "/blob/main/docs/ARCHITECTURE.md"))
                .servers(List.of(
                        new Server().url("/").description("The website that shows this page"),
                        new Server().url("http://localhost:8080").description("The backend on your computer")))
                .components(new Components()
                        .addSecuritySchemes(
                                LOGIN,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .name("__Host-session")
                                        .description("The cookie that a browser gets after the login."))
                        .addSecuritySchemes(
                                CSRF_TOKEN,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-XSRF-TOKEN")
                                        .description("The value of the cookie XSRF-TOKEN. Get it with"
                                                + " GET /api/v1/csrf-token.")));
    }

    private static String introduction() {
        try {
            return new ClassPathResource("api/introduction.md")
                    .getContentAsString(StandardCharsets.UTF_8)
                    .replace("\r\n", "\n");
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** springdoc does not know our own rules. */
    @Bean
    PropertyCustomizer rulesOfFields() {
        return (schema, type) -> {
            var rules = Stream.ofNullable(type.getCtxAnnotations())
                    .flatMap(Stream::of)
                    .map(Annotation::annotationType)
                    .toList();

            if (rules.contains(NotEmpty.class) || rules.contains(NotBlank.class) || rules.contains(ValidName.class)) {
                schema.addExtension(NOT_EMPTY, true);
            }

            if (rules.contains(ValidEmail.class)) {
                schema.example("asha@example.com");
            } else if (schema instanceof StringSchema && EXAMPLES.containsKey(type.getPropertyName())) {
                schema.example(EXAMPLES.get(type.getPropertyName()));
            }

            ValidPassword password = findPasswordRule(type.getCtxAnnotations());

            if (password != null) {
                schema.minLength(ValidPassword.MIN_CHARACTERS)
                        .maxLength(ValidPassword.MAX_BYTES)
                        .description(
                                "The upper limit counts bytes. Most letters need 1 byte, but Hindi letters need 3.");

                if (!password.optional()) {
                    type.getParent().addRequiredItem(type.getPropertyName());
                }
            }

            return schema;
        };
    }

    private static ValidPassword findPasswordRule(Annotation[] annotations) {
        return Stream.ofNullable(annotations)
                .flatMap(Stream::of)
                .filter(ValidPassword.class::isInstance)
                .map(ValidPassword.class::cast)
                .findFirst()
                .orElse(null);
    }

    @Bean
    OperationCustomizer ownErrors() {
        return (operation, method) -> {
            ApiErrors own = method.getMethodAnnotation(ApiErrors.class);

            if (own != null) {
                operation.addExtension(
                        ERRORS_OF_THIS_ADDRESS,
                        Stream.of(own.value()).map(ErrorAnswer::of).toList());
            }

            // Only an address for users who are logged in needs their ID. The logout also works without one.
            boolean needsLogin = Stream.of(method.getMethodParameters())
                    .anyMatch(parameter ->
                            parameter.hasParameterAnnotation(AuthenticationPrincipal.class) && !parameter.isOptional());

            if (needsLogin) {
                operation.addExtension(LOGIN_NEEDED, true);
            }

            // springdoc writes that the form may be missing.
            if (takesAFile(operation)) {
                operation.getRequestBody().required(true);
            }

            return operation;
        };
    }

    @Bean
    OpenApiCustomizer correctFields() {
        return contract -> {
            for (Schema<?> schema : contract.getComponents().getSchemas().values()) {
                if (schema.getProperties() != null) {
                    schema.getProperties().values().forEach(ApiContractConfiguration::correctShortestText);
                    schema.getProperties().values().forEach(ApiContractConfiguration::allowNoChoice);
                    schema.getProperties().replaceAll((name, field) -> allowNoRecord(field));
                }
            }
        };
    }

    /** springdoc writes "minLength: 0" for every "@Size(max = ...)", also when the field must not be empty. */
    private static void correctShortestText(Schema<?> field) {
        boolean isNotEmpty =
                field.getExtensions() != null && field.getExtensions().remove(NOT_EMPTY) != null;

        if (Integer.valueOf(0).equals(field.getMinLength())) {
            field.minLength(isNotEmpty ? 1 : null);
        }
    }

    /** For a list of words that may be empty, springdoc leaves the empty value out of the list. */
    private static void allowNoChoice(Schema<?> field) {
        if (canBeEmpty(field) && field.getEnum() != null) {
            field.getEnum().add(null);
        }
    }

    /** For a record inside a record that may be empty, springdoc writes a type that nothing can match. */
    private static Schema<?> allowNoRecord(Schema<?> field) {
        if (!canBeEmpty(field) || field.get$ref() == null) {
            return field;
        }

        return new Schema<>()
                .anyOf(List.of(new Schema<>().$ref(field.get$ref()), new Schema<>().types(Set.of("null"))));
    }

    private static boolean canBeEmpty(Schema<?> field) {
        return field.getTypes() != null && field.getTypes().contains("null");
    }

    /**
     * Our answers and their parts always have all their fields. Without this, the frontend would have to check each one.
     */
    @Bean
    OpenApiCustomizer fieldsOfAnswers() {
        return contract -> contract.getComponents().getSchemas().forEach((name, schema) -> {
            if (!name.endsWith("Request")) {
                needAllFields(schema);
            }
        });
    }

    private static void needAllFields(Schema<?> answer) {
        if (answer.getProperties() != null) {
            answer.setRequired(List.copyOf(answer.getProperties().keySet()));
        }
    }

    @Bean
    OpenApiCustomizer allErrors() {
        return contract -> {
            var codes = new TreeSet<String>();
            codes.add(NOT_FOUND.code());

            ApiContractGroups.addTo(contract);

            contract.getPaths()
                    .forEach((address, path) -> path.readOperationsMap().forEach((method, operation) -> {
                        // Two rules can give the same error, such as a wrong body and a wrong parameter.
                        List<ErrorAnswer> errors = Stream.concat(
                                        errorsOf(method, operation).stream(), errorsOfTheAdminArea(address).stream())
                                .filter(error -> !address.equals(WITHOUT_CSRF_TOKEN) || !error.equals(FORBIDDEN))
                                .distinct()
                                .toList();

                        // springdoc would use the names of our Java classes.
                        operation.tags(List.of(ApiContractGroups.chapterOf(address)));
                        operation.security(securityOf(errors));

                        errors.forEach(error -> codes.add(error.code()));
                        addErrors(contract.getComponents(), operation, errors);
                    }));

            contract.getComponents().addSchemas(PROBLEM, problem(codes));
        };
    }

    /** An empty list says that everybody can use the address. */
    private static List<SecurityRequirement> securityOf(List<ErrorAnswer> errors) {
        var needed = new SecurityRequirement();

        if (errors.contains(UNAUTHORIZED)) {
            needed.addList(LOGIN);
        }

        if (errors.contains(FORBIDDEN)) {
            needed.addList(CSRF_TOKEN);
        }

        return needed.isEmpty() ? List.of() : List.of(needed);
    }

    private static List<ErrorAnswer> errorsOf(HttpMethod method, Operation operation) {
        var errors = new ArrayList<ErrorAnswer>();

        if (takesAFile(operation)) {
            errors.add(BROKEN_UPLOAD);
        } else if (operation.getRequestBody() != null) {
            errors.addAll(ERRORS_OF_A_BODY);
        }

        if (hasParameter(operation)) {
            errors.add(VALIDATION_FAILED);
        }

        if (operation.getExtensions() != null && operation.getExtensions().remove(LOGIN_NEEDED) != null) {
            errors.add(UNAUTHORIZED);
        }

        if (method != HttpMethod.GET) {
            errors.add(FORBIDDEN);
        }

        errors.add(SERVER_ERROR);

        if (operation.getExtensions() != null
                && operation.getExtensions().remove(ERRORS_OF_THIS_ADDRESS) instanceof List<?> own) {
            own.forEach(error -> errors.add((ErrorAnswer) error));
        }

        return errors;
    }

    private static List<ErrorAnswer> errorsOfTheAdminArea(String address) {
        if (!address.startsWith("/api/v1/admin/")) {
            return List.of();
        }

        // This address opens the area, so it works while the area is locked.
        return address.equals("/api/v1/admin/access")
                ? List.of(UNAUTHORIZED, NOT_FOUND)
                : List.of(UNAUTHORIZED, NOT_FOUND, ADMIN_LOCKED);
    }

    private static boolean takesAFile(Operation operation) {
        return operation.getRequestBody() != null
                && operation
                        .getRequestBody()
                        .getContent()
                        .containsKey(org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE);
    }

    /** For example "?username=raj". It can be wrong, also when it may be left out. */
    private static boolean hasParameter(Operation operation) {
        return operation.getParameters() != null && !operation.getParameters().isEmpty();
    }

    private static void addErrors(Components components, Operation operation, List<ErrorAnswer> errors) {
        Map<Integer, List<ErrorAnswer>> byStatus =
                errors.stream().collect(Collectors.groupingBy(ErrorAnswer::status, TreeMap::new, Collectors.toList()));

        byStatus.forEach((status, sameStatus) -> {
            ApiResponse answer = answer(status, sameStatus);

            // Many addresses have the same single error, so write it only once.
            if (sameStatus.size() == 1) {
                String code = sameStatus.getFirst().code();
                components.addResponses(code, answer);
                answer = new ApiResponse().$ref(code);
            }

            operation.getResponses().addApiResponse(String.valueOf(status), answer);
        });
    }

    private static ApiResponse answer(int status, List<ErrorAnswer> errors) {
        String description = errors.stream()
                .map(error -> error.code() + ": " + error.message())
                .sorted()
                .collect(Collectors.joining("\n"));

        List<String> codes = errors.stream().map(ErrorAnswer::code).sorted().toList();

        Schema<?> schema = new Schema<>()
                .allOf(List.of(new Schema<>().$ref(PROBLEM), new ObjectSchema().addProperty("code", oneOf(codes))));

        ApiResponse answer = new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/problem+json", new MediaType().schema(schema)));

        if (status == 429) {
            answer.addHeaderObject(
                    "Retry-After",
                    new Header().description("How many seconds to wait.").schema(new IntegerSchema()));
        }

        return answer;
    }

    /** The error format from docs/CODE_RULES.md. */
    private static Schema<?> problem(Iterable<String> codes) {
        Schema<?> wrongField = new ObjectSchema()
                .addProperty("field", new StringSchema().description("Missing when the whole request is wrong."))
                .addProperty("message", new StringSchema());
        wrongField.setRequired(List.of("message"));

        Schema<?> problem = new ObjectSchema()
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema().description("The message for the user."))
                .addProperty("instance", new StringSchema().description("The address of the request."))
                .addProperty("code", oneOf(codes).description("A fixed name. Check this, never the text."))
                .addProperty("errors", new ArraySchema().items(wrongField).description("Only for VALIDATION_FAILED."))
                .addProperty("errorId", new StringSchema().format("uuid").description("Only for errors on our side."));
        problem.setRequired(List.of("title", "status", "detail", "code"));

        return problem;
    }

    private static Schema<?> oneOf(Iterable<String> values) {
        var schema = new StringSchema();
        values.forEach(schema::addEnumItem);

        return schema;
    }

    record ErrorAnswer(int status, String code, String message) {

        /** In the contract, for an error with a text that is different each time. */
        private static final String OWN_TEXT = "The text says why.";

        /** Asks the exception itself, so the contract can never show another code than the API sends. */
        static ErrorAnswer of(Class<? extends ApiException> type) {
            var body = create(type).getBody();

            return new ErrorAnswer(
                    body.getStatus(), (String) body.getProperties().get("code"), body.getDetail());
        }

        private static ApiException create(Class<? extends ApiException> type) {
            if (type == TooManyRequestsException.class) {
                return new TooManyRequestsException(Duration.ZERO);
            }

            try {
                var constructor = type.getDeclaredConstructors()[0];
                constructor.setAccessible(true);
                boolean hasFixedText = constructor.getParameterCount() == 0;

                return (ApiException) (hasFixedText ? constructor.newInstance() : constructor.newInstance(OWN_TEXT));
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("The API contract cannot create " + type.getName(), exception);
            }
        }
    }
}
