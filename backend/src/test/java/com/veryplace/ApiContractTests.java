package com.veryplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.veryplace.ApiContractConfiguration.ErrorAnswer;
import com.veryplace.account.internal.google.GoogleLoginContract;
import com.veryplace.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.core.util.Separators.Spacing;
import tools.jackson.databind.json.JsonMapper;

/** Keeps "openapi.json" the same as our code. The frontend makes its types from that file. */
@Import({TestcontainersConfiguration.class, ApiContractConfiguration.class, GoogleLoginContract.class})
@SpringBootTest(
        properties = {
            "springdoc.paths-to-match=/api/v1/**",
            "springdoc.default-produces-media-type=application/json",
            "springdoc.writer-with-order-by-keys=true",
            // Shows the fields of a question in the address one by one.
            "springdoc.default-flat-param-object=true",
            // ApiContractConfiguration writes the errors.
            "springdoc.override-with-generic-response=false"
        })
@AutoConfigureMockMvc
class ApiContractTests {

    private static final Path CONTRACT = Path.of("openapi.json");

    @Autowired
    MockMvc mvc;

    @Autowired
    WebApplicationContext app;

    @Autowired
    JsonMapper json;

    @Test
    void contractIsTheSameAsTheCode() throws Exception {
        String current = contractFromCode();

        // Set by "make api".
        if (Boolean.getBoolean("api.update")) {
            Files.writeString(CONTRACT, current);
        }

        assertThat(CONTRACT)
                .as("The API has changed. Run \"make api\" and check the difference.")
                .hasContent(current);
    }

    @Test
    void contractHasEveryErrorOfOurCode() throws Exception {
        List<String> codes = JsonPath.read(contractFromCode(), "$.components.schemas.Problem.properties.code.enum");

        var missing = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("com.veryplace").stream()
                        .filter(type ->
                                type.isAssignableTo(ApiException.class) && !type.isEquivalentTo(ApiException.class))
                        .map(type -> ErrorAnswer.of(type.reflect().asSubclass(ApiException.class))
                                .code())
                        .filter(code -> !codes.contains(code));

        assertThat(missing).as("Add new errors to @ApiErrors of their address").isEmpty();
    }

    /** So the page for developers has no holes. */
    @Test
    void everyAddressHasAChapterAndAnExplanation() throws Exception {
        String contract = contractFromCode();
        List<Map<String, Object>> operations = JsonPath.read(contract, "$.paths.*.*");
        List<String> chapters = JsonPath.read(contract, "$.tags[*].name");
        List<String> chaptersInParts = JsonPath.read(contract, "$['x-tagGroups'][*].tags[*]");

        List<String> usedChapters = JsonPath.read(contract, "$.paths.*.*.tags[*]");

        assertThat(chaptersInParts).containsExactlyElementsOf(chapters);
        assertThat(usedChapters).hasSameSizeAs(operations).containsAll(chapters);
        assertThat(operations)
                .allSatisfy(operation -> assertThat(operation)
                        .as("%s", operation.get("operationId"))
                        .containsKeys("summary", "description", "security"));

        // A number at the end means that two methods in our controllers have the same name.
        assertThat(operations)
                .extracting(operation -> operation.get("operationId").toString())
                .noneMatch(name -> name.matches(".*_\\d+"));
    }

    /** The contract knows only the short name. With two types of the same name, it would describe one of them wrongly. */
    @Test
    void everyAnswerAndRequestHasItsOwnName() {
        Map<String, List<String>> types = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("com.veryplace").stream()
                        .filter(JavaClass::isRecord)
                        .filter(type -> type.getName().matches(".*(Response|Request)(\\$.*)?"))
                        .collect(Collectors.groupingBy(
                                JavaClass::getSimpleName, Collectors.mapping(JavaClass::getName, Collectors.toList())));

        assertThat(types).allSatisfy((name, found) -> assertThat(found).as(name).hasSize(1));
    }

    @Test
    void contractHasTheRulesForANewPassword() throws Exception {
        Map<String, Object> signUp = JsonPath.read(contractFromCode(), "$.components.schemas.SignUpRequest");

        assertThat(JsonPath.<List<String>>read(signUp, "$.required")).contains("password");
        assertThat(JsonPath.<Map<String, Object>>read(signUp, "$.properties.password"))
                .containsEntry("minLength", 6)
                .containsEntry("maxLength", 72);
    }

    // The library writes 0 for "@NotEmpty @Size(max = 72)".
    @Test
    void contractDoesNotAllowAnEmptyField() throws Exception {
        Map<String, Object> password =
                JsonPath.read(contractFromCode(), "$.components.schemas.LoginRequest.properties.password");

        assertThat(password).containsEntry("minLength", 1);
    }

    @Test
    void contractSaysWhichFieldsOfAnAnswerCanBeEmpty() throws Exception {
        Map<String, Object> account = JsonPath.read(contractFromCode(), "$.components.schemas.AccountResponse");

        assertThat(JsonPath.<List<String>>read(account, "$.required")).contains("name", "username");
        assertThat(JsonPath.<Object>read(account, "$.properties.username.type")).isEqualTo(List.of("string", "null"));
        assertThat(JsonPath.<Object>read(account, "$.properties.name.type")).isEqualTo("string");
    }

    // The library allows an empty value for the field, but leaves it out of the list of words.
    @Test
    void contractAllowsNoChoiceInAListOfWords() throws Exception {
        Map<String, Object> schemas = JsonPath.read(contractFromCode(), "$.components.schemas");

        assertThat(JsonPath.<List<String>>read(schemas, "$.SettingsResponse.properties.theme.enum"))
                .containsExactly("light", "dark", null);
        assertThat(JsonPath.<List<String>>read(schemas, "$.UpdateSettingsRequest.properties.theme.enum"))
                .containsExactly("light", "dark");
    }

    @Test
    void contractHasTheRulesAndErrorsOfAQuestionInTheAddress() throws Exception {
        Map<String, Object> check = JsonPath.read(contractFromCode(), "$.paths['/api/v1/username-availability'].get");

        assertThat(JsonPath.<List<String>>read(check, "$.parameters[*].name")).containsExactly("username");
        assertThat(JsonPath.<List<Boolean>>read(check, "$.parameters[*].required"))
                .containsExactly(true);
        assertThat(JsonPath.<List<String>>read(check, "$.parameters[*].schema.pattern"))
                .hasSize(1);
        assertThat(JsonPath.<Map<String, Object>>read(check, "$.responses")).containsKeys("200", "400", "401", "429");
    }

    @Test
    void contractSaysThatAnOptionalQuestionCanBeWrongToo() throws Exception {
        Map<String, Object> history =
                JsonPath.read(contractFromCode(), "$.paths['/api/v1/accounts/me/security-events'].get");

        assertThat(JsonPath.<List<Boolean>>read(history, "$.parameters[*].required"))
                .containsExactly(false);
        assertThat(JsonPath.<Map<String, Object>>read(history, "$.responses")).containsKeys("200", "400", "401");
    }

    @Test
    void contractSaysThatAnUploadNeedsAFile() throws Exception {
        Map<String, Object> upload = JsonPath.read(contractFromCode(), "$.paths['/api/v1/files'].post");

        assertThat(JsonPath.<Boolean>read(upload, "$.requestBody.required")).isTrue();
        assertThat(JsonPath.<List<String>>read(upload, "$.requestBody.content['multipart/form-data'].schema.required"))
                .containsExactly("file");
        assertThat(JsonPath.<Map<String, Object>>read(upload, "$.responses")).containsKeys("400", "401", "413", "429");
    }

    @Test
    void contractShowsTheRealErrorFormat() throws Exception {
        var error = mvc.perform(post("/api/v1/auth/login")
                        .with(csrf().asHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn()
                .getResponse();

        Map<String, Object> inContract = JsonPath.read(contractFromCode(), "$.components.schemas.Problem.properties");
        Map<String, Object> real = JsonPath.read(error.getContentAsString(), "$");

        assertThat(error.getContentType()).isEqualTo("application/problem+json");
        assertThat(inContract.keySet()).containsAll(real.keySet());
        assertThat(real).containsKeys("title", "status", "detail", "code", "errors");
    }

    private String contractFromCode() throws Exception {
        // Without our security rules, because this address exists only in this test.
        var contract = MockMvcBuilders.webAppContextSetup(app)
                .build()
                .perform(get("/v3/api-docs"))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        var fourSpaces = new DefaultIndenter("    ", "\n");
        var printer = new DefaultPrettyPrinter(
                        Separators.createDefaultInstance().withObjectNameValueSpacing(Spacing.AFTER))
                .withObjectIndenter(fourSpaces)
                .withArrayIndenter(fourSpaces);

        return json.writer().with(printer).writeValueAsString(json.readTree(contract)) + "\n";
    }
}
