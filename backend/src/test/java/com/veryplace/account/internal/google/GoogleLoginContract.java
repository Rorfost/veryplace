package com.veryplace.account.internal.google;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Adds the login with Google to the API contract. It has no controller, so springdoc cannot find it. */
@TestConfiguration(proxyBeanMethods = false)
public class GoogleLoginContract {

    @Bean
    OpenApiCustomizer googleLogin() {
        return contract -> {
            var problems = new StringSchema();
            problems.description("Why a login with Google did not work. The login page gets it as ?error=...");
            Stream.of(GoogleLoginProblem.values()).map(Enum::name).forEach(problems::addEnumItem);
            contract.getComponents().addSchemas(GoogleLoginProblem.class.getSimpleName(), problems);

            var start = new Operation()
                    .operationId("logInWithGoogle")
                    .addTagsItem("Login and sign-up")
                    .security(List.of())
                    .summary("Log in with Google")
                    .description("Open it as a page, with a normal link. Later the user comes back to \"/login\"."
                            + " If it did not work, the address has \"error\" with a GoogleLoginProblem.")
                    .addParametersItem(new QueryParameter()
                            .name("keepLoggedIn")
                            .description("Stay logged in for 30 days.")
                            .schema(new BooleanSchema()))
                    .addParametersItem(new QueryParameter()
                            .name("next")
                            .description("The page to open after the login. \"/login\" gets it back and must check it.")
                            .schema(new StringSchema()))
                    .responses(new ApiResponses()
                            .addApiResponse("302", new ApiResponse().description("Opens the login page of Google.")));

            contract.getPaths().addPathItem(GoogleLoginConfiguration.START, new PathItem().get(start));
        };
    }
}
